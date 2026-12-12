/**
 * This is the source code of Cherrygram for Android.
 *
 * We do not and cannot prevent the use of our code,
 * but be respectful and credit the original author.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 *
 * Licensed under the GNU GPL v. 3 or later, with the additional terms
 * in ADDITIONAL_TERMS.md at the root of the repository.
 */

package uz.unnarsx.cherrygram.chats.gemini;

import static org.telegram.messenger.LocaleController.getString;
import static uz.unnarsx.cherrygram.chats.gemini.GeminiResultsBottomSheet.capitalFirst;
import static uz.unnarsx.cherrygram.chats.gemini.GeminiResultsBottomSheet.languageName;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.text.TextUtils;
import android.util.Base64;

import androidx.annotation.NonNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.FileLoader;
import org.telegram.messenger.LocaleController;
import org.telegram.messenger.MessageObject;
import org.telegram.messenger.R;
import org.telegram.messenger.Utilities;
import org.telegram.ui.ActionBar.AlertDialog;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ChatActivity;
import org.telegram.ui.Components.Bulletin;
import org.telegram.ui.Components.BulletinFactory;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import uz.unnarsx.cherrygram.chats.gemini.network.ApiClient;
import uz.unnarsx.cherrygram.core.CherrygramLogger;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

public class GeminiSDKImplementation {

    private static final int MAX_IMAGE_SIDE = 2048;

    public static void initGeminiConfig(
            BaseFragment baseFragment,
            ChatActivity chatActivity,
            CharSequence inputText, boolean translateText, boolean summarize,
            File mediaFile,
            boolean ocr, boolean transcribe
    ) {

        if (baseFragment == null || baseFragment.getParentActivity() == null || baseFragment.getContext() == null) return;

        AlertDialog progressDialog = new AlertDialog(
                baseFragment.getParentActivity(),
                AlertDialog.ALERT_TYPE_SPINNER,
                baseFragment.getResourceProvider()
        );

        AtomicBoolean cancelled = new AtomicBoolean();
        AtomicReference<Call> currentCall = new AtomicReference<>();

        progressDialog.setOnDismissListener(dialogInterface -> {
            cancelled.set(true);
            Call call = currentCall.get();
            if (call != null) call.cancel();
        });

        AndroidUtilities.runOnUIThread(() -> {
            try {
                if (!baseFragment.getParentActivity().isFinishing()) progressDialog.show();
            } catch (Exception e) {
                CherrygramLogger.e(e);
            }
        });

        Utilities.globalQueue.postRunnable(() -> {
            Bitmap inputBitmap = getBitmapFromFile(mediaFile);
            boolean hasImage = inputBitmap != null;

            BiConsumer<String, String> finish = (resultText, errorMessage) -> AndroidUtilities.runOnUIThread(() -> {
                try {
                    if (!baseFragment.getParentActivity().isFinishing() && progressDialog.isShowing()) progressDialog.dismiss();
                } catch (Exception e) {
                    CherrygramLogger.e(e);
                }

                if (errorMessage != null) {
                    if (baseFragment.getParentActivity() != null && !baseFragment.getParentActivity().isFinishing()) {
                        new AlertDialog.Builder(baseFragment.getContext(), AlertDialog.ALERT_TYPE_MESSAGE, baseFragment.getResourceProvider())
                                .setTitle(getString(R.string.CP_GeminiAI_Header))
                                .setMessage(errorMessage)
                                .setPositiveButton(getString(R.string.OK), null)
                                .create()
                                .show();
                    }
                    return;
                }

                if (translateText || transcribe || summarize || hasImage || ocr) {
                    int subtitle = getBottomSheetSubtitle(translateText, transcribe, summarize, hasImage, ocr);
                    GeminiResultsBottomSheet.showAlert(baseFragment, chatActivity, resultText, subtitle);
                } else {
                    BulletinFactory.global()
                            .createSuccessBulletin(getString(R.string.YourPasswordSuccess), baseFragment.getResourceProvider())
                            .setDuration(Bulletin.DURATION_SHORT)
                            .show();

                    if (chatActivity != null && chatActivity.getChatActivityEnterView() != null && chatActivity.getChatActivityEnterView().getEditField() != null) {
                        chatActivity.getChatActivityEnterView().getEditField().setText(resultText);
                    }
                }
            });

            JsonObject body = new JsonObject();
            if (!addContents(body, inputText, inputBitmap, mediaFile, ocr, translateText, transcribe, summarize)) {
                finish.accept(null, "Unable to read the media file");
                return;
            }

            JsonObject generationConfig = new JsonObject();
            generationConfig.addProperty("temperature", CherrygramMessagesConfig.INSTANCE.getGeminiTemperatureValue() / 10f);
            generationConfig.addProperty("topK", 10);
            generationConfig.addProperty("topP", 0.5f);
            body.add("generationConfig", generationConfig);

            JsonArray safetySettings = new JsonArray();
            for (String category : new String[]{
                    "HARM_CATEGORY_HARASSMENT",
                    "HARM_CATEGORY_HATE_SPEECH",
                    "HARM_CATEGORY_SEXUALLY_EXPLICIT",
                    "HARM_CATEGORY_DANGEROUS_CONTENT"
            }) {
                JsonObject setting = new JsonObject();
                setting.addProperty("category", category);
                setting.addProperty("threshold", "BLOCK_NONE");
                safetySettings.add(setting);
            }
            body.add("safetySettings", safetySettings);

            String modelName = CherrygramMessagesConfig.INSTANCE.getGeminiModelName().trim().replace("models/", "");

            Request request;
            try {
                request = new Request.Builder()
                        .url(ApiClient.getUrl("/" + modelName + ":generateContent"))
                        .header("x-goog-api-key", CherrygramMessagesConfig.INSTANCE.getGeminiApiKey().trim())
                        .header("Accept-Language", LocaleController.getInstance().getCurrentLocale().getLanguage())
                        .post(RequestBody.create(body.toString(), MediaType.get("application/json")))
                        .build();
            } catch (IllegalArgumentException e) {
                finish.accept(null, e.toString());
                return;
            }

            Call call = ApiClient.createClient().newCall(request);
            currentCall.set(call);
            if (cancelled.get()) return;

            call.enqueue(new Callback() {
                @Override
                public void onResponse(@NonNull Call call, @NonNull Response response) {
                    try (Response r = response) {
                        String responseBody = r.body().string();

                        if (!r.isSuccessful()) {
                            CherrygramLogger.e(() -> "Ошибка API_ERROR: " + r.code() + " " + responseBody);

                            finish.accept(null, ApiClient.getErrorMessage(r.code(), responseBody));
                            return;
                        }

                        StringBuilder text = new StringBuilder();
                        JsonArray candidates = JsonParser.parseString(responseBody).getAsJsonObject().getAsJsonArray("candidates");
                        if (candidates != null && !candidates.isEmpty()) {
                            JsonObject candidateContent = candidates.get(0).getAsJsonObject().getAsJsonObject("content");
                            if (candidateContent != null && candidateContent.has("parts")) {
                                for (JsonElement part : candidateContent.getAsJsonArray("parts")) {
                                    JsonObject partObject = part.getAsJsonObject();
                                    if (partObject.has("text")) text.append(partObject.get("text").getAsString());
                                }
                            }
                        }

                        String resultText = text.toString().strip();
                        if (resultText.isEmpty()) {
                            finish.accept(null, "Empty response\n" + responseBody);
                            return;
                        }

                        CherrygramLogger.i(() -> "успешный ответ: " + resultText);
                        finish.accept(resultText, null);
                    } catch (Exception e) {
                        CherrygramLogger.e(e);
                        finish.accept(null, e.toString());
                    }
                }

                @Override
                public void onFailure(@NonNull Call call, @NonNull IOException e) {
                    if (call.isCanceled()) return;

                    CherrygramLogger.e(e);
                    finish.accept(null, e.toString());
                }
            });
        });

    }

    private static boolean addContents(
            JsonObject body,
            CharSequence inputText,
            Bitmap inputBitmap,
            File mediaFile,
            boolean ocr,
            boolean translateText,
            boolean transcribe,
            boolean summarize) {

        String systemPrompt;
        JsonArray parts = new JsonArray();

        if (inputBitmap != null || ocr) {
            if (inputBitmap == null) return false;

            if (ocr) { // OCR - Optical Character Recognition
                systemPrompt = "You are an OCR assistant. Extract and return only the exact text written in the image. " +
                        "Preserve the original language and formatting as much as possible. " +
                        "Do not translate, interpret, or explain the text. Output only the plain extracted text, without any introductions or extra words.";
            } else { // Describing picture
                String lang = LocaleController.getInstance().getCurrentLocale().getDisplayLanguage(Locale.ENGLISH);
                systemPrompt = "Describe the content of the image clearly and concisely in " + lang + ". " +
                        "Focus on the main objects, people, or scene. Do not add any explanations or introductions. " +
                        "Output only the description.";
            }

            ByteArrayOutputStream imageBytes = new ByteArrayOutputStream();
            inputBitmap.compress(Bitmap.CompressFormat.JPEG, 80, imageBytes);
            addInlineData(parts, "image/jpeg", imageBytes.toByteArray());
        } else if (translateText) { // Message translation
            String lang = capitalFirst(languageName(CherrygramMessagesConfig.INSTANCE.getTranslationTargetGemini()));
            systemPrompt = "You are a professional translator. Translate all input text into " +
                    lang + " accurately and naturally, preserving the original meaning, tone, and context. " +
                    "Do not add explanations or comments. Just return the translated text without any introduction or closing phrases.";

            addText(parts, inputText.toString());
        } else if (transcribe) { // Voice to text
            byte[] audioBytes = readBytesCompat(mediaFile);
            if (audioBytes == null) return false;

            if (summarize) {
                systemPrompt = "You are an assistant that transcribes and then summarizes spoken content. " +
                        "First, accurately and fully transcribe the voice message, keeping the original language. " +
                        "Then, briefly summarize the transcribed text in the same language. " +
                        "Output only the final summary. Do not include the full transcription, " +
                        "and do not add any extra words like 'Summary' or 'Transcription'. " +
                        "Do not explain or comment. The output must be plain and concise.";
            } else {
                systemPrompt = "You are a speech-to-text transcriber. Accurately transcribe the spoken content from the provided audio without translating it. " +
                        "Keep the original language of the speaker. Do not explain or comment on the content. " +
                        "Return only the plain transcribed text, without any headers, summaries, or formatting.";
            }

            addInlineData(parts, "audio/ogg", audioBytes);
        } else { // Answer only to text
            if (summarize) {
                systemPrompt = "Summarize the text provided by the user briefly and clearly in the same language it is written in. " +
                        "Do not include any introductions, labels, or closing remarks. " +
                        "Return only the summary as plain text.";
            } else {
                systemPrompt = CherrygramMessagesConfig.INSTANCE.getGeminiSystemPrompt().trim();
            }

            addText(parts, inputText.toString());
        }

        CherrygramLogger.d(() -> "промпт: " + systemPrompt);

        if (!systemPrompt.isEmpty()) {
            JsonArray systemParts = new JsonArray();
            addText(systemParts, systemPrompt);
            JsonObject systemInstruction = new JsonObject();
            systemInstruction.add("parts", systemParts);
            body.add("systemInstruction", systemInstruction);
        }

        JsonObject content = new JsonObject();
        content.add("parts", parts);
        JsonArray contents = new JsonArray();
        contents.add(content);
        body.add("contents", contents);

        return true;
    }

    private static void addText(JsonArray parts, String text) {
        JsonObject part = new JsonObject();
        part.addProperty("text", text);
        parts.add(part);
    }

    private static void addInlineData(JsonArray parts, String mimeType, byte[] data) {
        JsonObject inlineData = new JsonObject();
        inlineData.addProperty("mimeType", mimeType);
        inlineData.addProperty("data", Base64.encodeToString(data, Base64.NO_WRAP));

        JsonObject part = new JsonObject();
        part.add("inlineData", inlineData);
        parts.add(part);
    }

    public static void injectGeminiForMedia(
            BaseFragment baseFragment,
            ChatActivity chatActivity,
            MessageObject messageObject,
            boolean isOCR,
            boolean transcribe,
            boolean summarize
    ) {
        if (getMediaFile(messageObject, baseFragment).exists()) {
            initGeminiConfig(
                    baseFragment,
                    chatActivity,
                    "", false, summarize,
                    getMediaFile(messageObject, baseFragment),
                    isOCR, transcribe
            );
            if ((transcribe || summarize) && !messageObject.isOut() && messageObject.isContentUnread()) baseFragment.getMessagesController().markMessageContentAsRead(messageObject);
        } else {
            showDownloadAlert(baseFragment);
        }
    }

    public static File getMediaFile(MessageObject messageObject, BaseFragment baseFragment) {
        File file = null;
        if (!TextUtils.isEmpty(messageObject.messageOwner.attachPath)) {
            file = new File(messageObject.messageOwner.attachPath);
            if (!file.exists()) {
                file = null;
            }
        }
        if (file == null) {
            file = FileLoader.getInstance(baseFragment.getCurrentAccount()).getPathToMessage(messageObject.messageOwner, false, true);
        }
        if (file != null && !file.exists()) {
            file = FileLoader.getInstance(baseFragment.getCurrentAccount()).getPathToMessage(messageObject.messageOwner, true, true);
        }
        return file;
    }

    private static int getBottomSheetSubtitle(boolean translateText, boolean transcribe, boolean summarize, boolean hasImage, boolean ocr) {
        if (summarize) return GeminiResultsBottomSheet.GEMINI_TYPE_SUMMARIZE;
        if (translateText) return GeminiResultsBottomSheet.GEMINI_TYPE_TRANSLATE;
        if (transcribe) return GeminiResultsBottomSheet.GEMINI_TYPE_TRANSCRIBE;
        if (hasImage && !ocr) return GeminiResultsBottomSheet.GEMINI_TYPE_EXPLANATION;
        if (hasImage && ocr) return GeminiResultsBottomSheet.GEMINI_TYPE_OCR;
        return 0;
    }

    private static Bitmap getBitmapFromFile(File file) {
        if (file == null || !file.exists()) return null;

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), options);
        if (options.outWidth <= 0 || options.outHeight <= 0) return null;

        options.inSampleSize = 1;
        while (Math.max(options.outWidth, options.outHeight) / options.inSampleSize > MAX_IMAGE_SIDE) {
            options.inSampleSize *= 2;
        }
        options.inJustDecodeBounds = false;

        return BitmapFactory.decodeFile(file.getAbsolutePath(), options);
    }

    private static byte[] readBytesCompat(File file) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] data = new byte[4096];
            int nRead;
            while ((nRead = fis.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
        } catch (IOException e) {
            CherrygramLogger.e(e);
            return null;
        }
        return buffer.toByteArray();
    }

    private static void showDownloadAlert(BaseFragment baseFragment) {
        AlertDialog.Builder builder = new AlertDialog.Builder(baseFragment.getParentActivity(), baseFragment.getResourceProvider());
        builder.setTitle(getString(R.string.CP_GeminiAI_Header));
        builder.setPositiveButton(getString(R.string.OK), null);
        builder.setMessage(getString(R.string.PleaseDownload));
        baseFragment.showDialog(builder.create());
    }

}
