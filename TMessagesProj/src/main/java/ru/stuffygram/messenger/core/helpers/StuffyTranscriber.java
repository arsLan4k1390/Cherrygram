package ru.stuffygram.messenger.core.helpers;

import static org.telegram.messenger.LocaleController.getString;
import static org.telegram.messenger.LocaleController.formatString;

import android.media.MediaCodec;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.os.Build;
import android.text.TextUtils;

import org.json.JSONObject;
import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.DispatchQueue;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.MessagesStorage;
import org.telegram.messenger.NotificationCenter;
import org.telegram.messenger.R;
import org.telegram.tgnet.TLRPC;
import org.telegram.ui.Cells.ChatMessageCell;
import org.telegram.ui.Components.BulletinFactory;
import org.telegram.ui.Components.TranscribeButton;
import org.telegram.ui.LaunchActivity;
import org.telegram.ui.ActionBar.BaseFragment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ShortBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;


/**
 * Stuffygram: бесплатная расшифровка голосовых сообщений и кружков прямо на устройстве —
 * без Premium и без ключей API. Декодируем медиа в PCM 16 кГц и распознаём офлайн-моделью Vosk.
 */
public final class StuffyTranscriber {

    private static final String MODELS_URL = "https://alphacephei.com/vosk/models/";
    private static final DispatchQueue queue = new DispatchQueue("StuffyTranscriber");
    private static final HashSet<Integer> inProgress = new HashSet<>();
    private static final ArrayList<String> modelDirs = new ArrayList<>();

    private StuffyTranscriber() {}

    /** Расшифровка на устройстве включена и доступна (и ей не мешает облачная расшифровка Gemini). */
    public static boolean useLocalTranscription() {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP
                && ru.stuffygram.messenger.core.configs.StuffyConfig.isFreeTranscription()
                && !TranscribeButton.useGeminiTranscription();
    }

    public static void transcribe(MessageObject messageObject, ChatMessageCell.ChatMessageCellDelegate delegate) {
        if (messageObject == null || messageObject.messageOwner == null || !messageObject.isSent()) {
            return;
        }
        final int account = messageObject.currentAccount;

        // Уже расшифровано — просто открываем панель с текстом
        if (!TextUtils.isEmpty(messageObject.messageOwner.voiceTranscription)) {
            TranscribeButton.openVideoTranscription(messageObject);
            messageObject.messageOwner.voiceTranscriptionOpen = true;
            MessagesStorage.getInstance(account).updateMessageVoiceTranscriptionOpen(messageObject.getDialogId(), messageObject.getId(), messageObject.messageOwner);
            AndroidUtilities.runOnUIThread(() -> NotificationCenter.getInstance(account).postNotificationName(NotificationCenter.voiceTranscriptionUpdate, messageObject, null, null, (Boolean) true, (Boolean) true));
            return;
        }

        final int key = android.util.Objects.hash(account, messageObject.getDialogId(), messageObject.getId());
        if (!inProgress.add(key)) {
            return;
        }
        TranscribeButton.setLocalTranscribing(messageObject, true);

        final File file = FileLoader.getInstance(account).getPathToMessage(messageObject.messageOwner);
        if (file == null || !file.exists()) {
            // Медиа ещё не скачано — просим скачать, пользователь нажмёт кнопку ещё раз
            final TLRPC.Document document = MessageObject.getDocument(messageObject.messageOwner);
            if (document != null) {
                FileLoader.getInstance(account).loadFile(document, messageObject, 1, 1);
            }
            inProgress.remove(key);
            TranscribeButton.setLocalTranscribing(messageObject, false);
            bulletin(delegate, getString(R.string.ST_Transcription_DownloadFirst));
            return;
        }

        final BaseFragment fragment = fragmentOf(delegate);
        bulletin(delegate, getString(R.string.ST_Transcription_Recognizing));

        final String lang = ru.stuffygram.messenger.core.configs.StuffyConfig.getTranscriptionLang();
        queue.postRunnable(() -> {
            try {
                final File modelDir = ensureModel(lang, fragment);
                if (modelDir == null) {
                    throw new Exception("model unavailable");
                }
                final byte[] pcm = decodeToPcm16k(file);
                final String text = recognize(modelDir, pcm);
                AndroidUtilities.runOnUIThread(() -> {
                    inProgress.remove(key);
                    if (TextUtils.isEmpty(text)) {
                        TranscribeButton.setLocalTranscribing(messageObject, false);
                        bulletin(delegate, getString(R.string.ST_Transcription_Empty));
                    } else {
                        // Текст попадает в родную панель расшифровки и сохраняется в базе, как у Premium
                        TranscribeButton.finishTranscription(messageObject, -System.currentTimeMillis(), text);
                    }
                });
            } catch (Exception e) {
                FileLog.e(e);
                AndroidUtilities.runOnUIThread(() -> {
                    inProgress.remove(key);
                    TranscribeButton.setLocalTranscribing(messageObject, false);
                    bulletin(delegate, getString(R.string.ST_Transcription_Failed));
                });
            }
        });
    }

    /* ------------------------------------------------------------------ распознавание */

    private static String recognize(File modelDir, byte[] pcm) throws Exception {
        org.vosk.Model model = null;
        org.vosk.Recognizer recognizer = null;
        try {
            model = new org.vosk.Model(modelDir.getPath());
            recognizer = new org.vosk.Recognizer(model, 16000.0f);
            final int chunk = 8000;
            for (int offset = 0; offset < pcm.length; offset += chunk) {
                final byte[] part = offset + chunk <= pcm.length ? Arrays.copyOfRange(pcm, offset, offset + chunk) : Arrays.copyOfRange(pcm, offset, pcm.length);
                recognizer.acceptWaveForm(part, part.length);
            }
            final String json = recognizer.getFinalResult();
            if (json == null) {
                return "";
            }
            return new JSONObject(json).optString("text", "").trim();
        } finally {
            if (recognizer != null) {
                try { recognizer.close(); } catch (Exception ignored) {}
            }
            if (model != null) {
                try { model.close(); } catch (Exception ignored) {}
            }
        }
    }

    /* ------------------------------------------------------------------ декодирование медиа → PCM 16 кГц, моно */

    private static byte[] decodeToPcm16k(File file) throws Exception {
        final MediaExtractor extractor = new MediaExtractor();
        extractor.setDataSource(file.getPath());
        MediaFormat format = null;
        int trackIndex = -1;
        for (int i = 0; i < extractor.getTrackCount(); i++) {
            final MediaFormat f = extractor.getTrackFormat(i);
            final String mime = f.getString(MediaFormat.KEY_MIME);
            if (mime != null && mime.startsWith("audio/")) {
                format = f;
                trackIndex = i;
                break;
            }
        }
        if (format == null) {
            extractor.release();
            throw new Exception("no audio track");
        }
        extractor.selectTrack(trackIndex);
        final String mime = format.getString(MediaFormat.KEY_MIME);
        final MediaCodec codec = MediaCodec.createDecoderByType(mime);
        codec.configure(format, null, null, 0);
        codec.start();

        final ArrayList<short[]> chunks = new ArrayList<>();
        final ArrayList<Integer> rates = new ArrayList<>();
        int totalSamples = 0;
        int sampleRate = format.containsKey(MediaFormat.KEY_SAMPLE_RATE) ? format.getInteger(MediaFormat.KEY_SAMPLE_RATE) : 48000;
        int channels = format.containsKey(MediaFormat.KEY_CHANNEL_COUNT) ? format.getInteger(MediaFormat.KEY_CHANNEL_COUNT) : 1;

        final MediaCodec.BufferInfo info = new MediaCodec.BufferInfo();
        boolean inputDone = false;
        boolean outputDone = false;
        while (!outputDone) {
            if (!inputDone) {
                final int inIndex = codec.dequeueInputBuffer(10000);
                if (inIndex >= 0) {
                    final ByteBuffer buffer = codec.getInputBuffer(inIndex);
                    final int sampleSize = buffer == null ? -1 : extractor.readSampleData(buffer, 0);
                    if (sampleSize < 0) {
                        codec.queueInputBuffer(inIndex, 0, 0, 0, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
                        inputDone = true;
                    } else {
                        codec.queueInputBuffer(inIndex, 0, sampleSize, extractor.getSampleTime(), 0);
                        extractor.advance();
                    }
                }
            }
            final int outIndex = codec.dequeueOutputBuffer(info, 10000);
            if (outIndex >= 0) {
                final ByteBuffer out = codec.getOutputBuffer(outIndex);
                if (info.size > 0 && out != null) {
                    out.position(info.offset);
                    out.limit(info.offset + info.size);
                    final ShortBuffer samples = out.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer();
                    final int frameCount = samples.remaining() / Math.max(1, channels);
                    final short[] mono = new short[frameCount];
                    for (int i = 0, j = 0; i < frameCount; i++) {
                        int acc = 0;
                        for (int c = 0; c < channels; c++) {
                            acc += samples.get(j++);
                        }
                        mono[i] = (short) (acc / channels);
                    }
                    chunks.add(mono);
                    rates.add(sampleRate);
                    totalSamples += frameCount;
                }
                codec.releaseOutputBuffer(outIndex, false);
                if ((info.flags & MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                    outputDone = true;
                }
            } else if (outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                final MediaFormat of = codec.getOutputFormat();
                if (of.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                    sampleRate = of.getInteger(MediaFormat.KEY_SAMPLE_RATE);
                }
                if (of.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                    channels = of.getInteger(MediaFormat.KEY_CHANNEL_COUNT);
                }
            }
        }
        codec.stop();
        codec.release();
        extractor.release();
        if (totalSamples == 0) {
            throw new Exception("empty audio");
        }

        // Выход декодера (48 кГц у Opus/AAC, 44.1/48 кГц у MP4) → 16 кГц, линейная интерполяция
        int totalOut = 0;
        for (int c = 0, N = chunks.size(); c < N; c++) {
            totalOut += (int) (chunks.get(c).length * 16000L / rates.get(c));
        }
        final short[] out = new short[totalOut];
        int outPos = 0;
        for (int c = 0, N = chunks.size(); c < N; c++) {
            final short[] in = chunks.get(c);
            final int rate = rates.get(c);
            final int outLen = (int) (in.length * 16000L / rate);
            for (int o = 0; o < outLen; o++) {
                final double pos = o * (double) rate / 16000.0;
                final int i0 = Math.min(in.length - 1, (int) pos);
                final int i1 = Math.min(in.length - 1, i0 + 1);
                final double frac = pos - i0;
                out[outPos++] = (short) (in[i0] * (1.0 - frac) + in[i1] * frac);
            }
        }
        final byte[] pcm = new byte[outPos * 2];
        for (int i = 0; i < outPos; i++) {
            final short v = out[i];
            pcm[i * 2] = (byte) (v & 0xFF);
            pcm[i * 2 + 1] = (byte) ((v >> 8) & 0xFF);
        }
        return pcm;
    }

    /* ------------------------------------------------------------------ модели */

    private static String modelName(String lang) {
        return "en".equals(lang) ? "vosk-model-small-en-us-0.15" : "vosk-model-small-ru-0.22";
    }

    /** Директория модели; при отсутствии — скачивает (~45 МБ) и распаковывает. */
    private static File ensureModel(String lang, BaseFragment fragment) {
        final File dir = new File(new File(ApplicationLoader.getFilesDirFixed(), "vosk"), modelName(lang));
        if (new File(dir, "am/final.mdl").exists() || new File(dir, "conf/model.conf").exists()) {
            return dir;
        }
        synchronized (modelDirs) {
            if (modelDirs.contains(dir.getPath())) {
                return null;
            }
            modelDirs.add(dir.getPath());
        }
        try {
            final File tmp = new File(ApplicationLoader.getFilesDirFixed(), "vosk_" + System.currentTimeMillis() + ".zip");
            if (fragment != null) {
                AndroidUtilities.runOnUIThread(() -> {
                    try {
                        BulletinFactory.of(fragment).createSimpleBulletin(R.raw.transcribe, formatString("ST_Transcription_Downloading", R.string.ST_Transcription_Downloading, "45")).show(true);
                    } catch (Exception ignored) {}
                });
            }
            final HttpURLConnection connection = (HttpURLConnection) new URL(MODELS_URL + modelName(lang) + ".zip").openConnection();
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(60000);
            connection.connect();
            if (connection.getResponseCode() != 200) {
                connection.disconnect();
                return null;
            }
            try (InputStream is = connection.getInputStream(); FileOutputStream os = new FileOutputStream(tmp)) {
                final byte[] buffer = new byte[64 * 1024];
                int n;
                while ((n = is.read(buffer)) > 0) {
                    os.write(buffer, 0, n);
                }
            }
            connection.disconnect();

            dir.mkdirs();
            try (ZipInputStream zip = new ZipInputStream(new java.io.FileInputStream(tmp))) {
                ZipEntry entry;
                final byte[] buffer = new byte[64 * 1024];
                while ((entry = zip.getNextEntry()) != null) {
                    final File out = new File(dir, entry.getName());
                    if (entry.isDirectory()) {
                        out.mkdirs();
                        continue;
                    }
                    final File parent = out.getParentFile();
                    if (parent != null) {
                        parent.mkdirs();
                    }
                    try (FileOutputStream os = new FileOutputStream(out)) {
                        int n;
                        while ((n = zip.read(buffer)) > 0) {
                            os.write(buffer, 0, n);
                        }
                    }
                }
            }
            tmp.delete();
            return dir;
        } catch (Exception e) {
            FileLog.e(e);
            return null;
        } finally {
            synchronized (modelDirs) {
                modelDirs.remove(dir.getPath());
            }
        }
    }

    /* ------------------------------------------------------------------ мелочи */

    private static BaseFragment fragmentOf(ChatMessageCell.ChatMessageCellDelegate delegate) {
        if (delegate instanceof BaseFragment) {
            return (BaseFragment) delegate;
        }
        return LaunchActivity.getSafeLastFragment();
    }

    private static void bulletin(ChatMessageCell.ChatMessageCellDelegate delegate, CharSequence text) {
        final BaseFragment fragment = fragmentOf(delegate);
        if (fragment == null) {
            return;
        }
        AndroidUtilities.runOnUIThread(() -> {
            try {
                BulletinFactory.of(fragment).createSimpleBulletin(R.raw.transcribe, text).show(true);
            } catch (Exception ignored) {}
        });
    }
}
