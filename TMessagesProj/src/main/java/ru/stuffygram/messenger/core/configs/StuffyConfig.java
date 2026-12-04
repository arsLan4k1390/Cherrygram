package ru.stuffygram.messenger.core.configs;

import static org.telegram.messenger.ApplicationLoader.applicationContext;

import android.app.Activity;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;

import org.telegram.messenger.FileLog;
import org.telegram.messenger.LiteMode;
import org.telegram.ui.Components.blur3.LiquidGlassConfig;
import org.telegram.utils.glass.GlassEngine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Stuffygram: переключатели «Liquid Glass», «Режима призрака» и «Удалённых и изменённых сообщений».
 * Всё лежит в общих настройках приложения (mainconfig), по одному ключу на пункт.
 */
public final class StuffyConfig {

    private static final SharedPreferences prefs = applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE);

    private StuffyConfig() {}

    private static void put(String key, boolean value) {
        prefs.edit().putBoolean(key, value).apply();
    }

    /* ------------------------------------------------------------------ Liquid Glass */

    public static boolean isLiquidGlass() {
        return prefs.getBoolean(KEY_LIQUID_GLASS, true);
    }

    /** Один выключатель для всего «Liquid Glass»: линза на стекле, блики, свечение кромки. */
    public static void setLiquidGlass(boolean value) {
        put(KEY_LIQUID_GLASS, value);
        LiquidGlassConfig.forceLiquidGlass = value;
        LiquidGlassConfig.lensEverywhere = value;
        LiteMode.toggleFlag(LiteMode.FLAG_LIQUID_GLASS, value);
        GlassEngine.getCurrentGlassSettings();
    }

    public static final String KEY_LIQUID_GLASS = "ST_LiquidGlass";

    /* ------------------------------------------------------------------ Режим призрака */

    public static boolean isGhostEnabled() {
        return prefs.getBoolean(KEY_GHOST, false);
    }

    public static boolean isGhostHideOnline() {
        return prefs.getBoolean(KEY_GHOST_ONLINE, true);
    }

    public static boolean isGhostHideTyping() {
        return prefs.getBoolean(KEY_GHOST_TYPING, true);
    }

    public static boolean isGhostNoRead() {
        return prefs.getBoolean(KEY_GHOST_NO_READ, true);
    }

    public static boolean isGhostHideStoryViews() {
        return prefs.getBoolean(KEY_GHOST_STORIES, true);
    }

    public static boolean isGhostReadOnSend() {
        return prefs.getBoolean(KEY_GHOST_READ_ON_SEND, true);
    }

    public static boolean isGhostInstantOffline() {
        return prefs.getBoolean(KEY_GHOST_INSTANT_OFFLINE, true);
    }

    public static boolean isGhostBlockScreenshots() {
        return prefs.getBoolean(KEY_GHOST_SCREENSHOTS, true);
    }

    public static void setGhostEnabled(boolean value) {
        put(KEY_GHOST, value);
    }

    public static void setGhostHideOnline(boolean value) {
        put(KEY_GHOST_ONLINE, value);
    }

    public static void setGhostHideTyping(boolean value) {
        put(KEY_GHOST_TYPING, value);
    }

    public static void setGhostNoRead(boolean value) {
        put(KEY_GHOST_NO_READ, value);
    }

    public static void setGhostHideStoryViews(boolean value) {
        put(KEY_GHOST_STORIES, value);
    }

    public static void setGhostReadOnSend(boolean value) {
        put(KEY_GHOST_READ_ON_SEND, value);
    }

    public static void setGhostInstantOffline(boolean value) {
        put(KEY_GHOST_INSTANT_OFFLINE, value);
    }

    public static void setGhostBlockScreenshots(boolean value) {
        put(KEY_GHOST_SCREENSHOTS, value);
    }

    /** Исключения (белый список): чаты, в которых режим призрака не работает. */
    public static List<Long> getGhostExceptions() {
        final ArrayList<Long> result = new ArrayList<>();
        try {
            final Set<String> stored = prefs.getStringSet(KEY_GHOST_EXCEPTIONS, Collections.emptySet());
            if (stored != null) {
                for (String s : stored) {
                    try {
                        result.add(Long.parseLong(s));
                    } catch (NumberFormatException ignored) {}
                }
            }
        } catch (Exception e) {
            FileLog.e(e);
        }
        return result;
    }

    public static void setGhostExceptions(List<Long> dialogIds) {
        final HashSet<String> stored = new HashSet<>();
        for (long id : dialogIds) {
            stored.add(String.valueOf(id));
        }
        prefs.edit().putStringSet(KEY_GHOST_EXCEPTIONS, stored).apply();
    }

    /* Готовые проверки с учётом исключений: их и вызывают хуки в клиенте */

    /** Режим призрака действует на этот чат (включён и чат не в исключениях). */
    public static boolean ghostApplies(@Nullable Long dialogId) {
        if (!isGhostEnabled()) {
            return false;
        }
        if (dialogId == null) {
            return true;
        }
        return !getGhostExceptions().contains(dialogId);
    }

    public static boolean ghostHideOnline(@Nullable Long dialogId) {
        return isGhostHideOnline() && ghostApplies(dialogId);
    }

    public static boolean ghostHideTyping(long dialogId) {
        return isGhostHideTyping() && ghostApplies(dialogId);
    }

    public static boolean ghostNoRead(long dialogId) {
        return isGhostNoRead() && ghostApplies(dialogId);
    }

    public static boolean ghostHideStoryViews() {
        return isGhostHideStoryViews() && isGhostEnabled();
    }

    public static boolean ghostReadOnSend(long dialogId) {
        return isGhostReadOnSend() && ghostApplies(dialogId);
    }

    public static boolean ghostInstantOffline() {
        return isGhostInstantOffline() && isGhostEnabled();
    }

    public static boolean ghostBlockScreenshots() {
        return isGhostBlockScreenshots() && isGhostEnabled();
    }

    public static final String KEY_GHOST = "ST_Ghost";
    public static final String KEY_GHOST_ONLINE = "ST_GhostOnline";
    public static final String KEY_GHOST_TYPING = "ST_GhostTyping";
    public static final String KEY_GHOST_NO_READ = "ST_GhostNoRead";
    public static final String KEY_GHOST_STORIES = "ST_GhostStories";
    public static final String KEY_GHOST_READ_ON_SEND = "ST_GhostReadOnSend";
    public static final String KEY_GHOST_INSTANT_OFFLINE = "ST_GhostInstantOffline";
    public static final String KEY_GHOST_SCREENSHOTS = "ST_GhostScreenshots";
    public static final String KEY_GHOST_EXCEPTIONS = "ST_GhostExceptions";

    /* ------------------------------------------------------------------ Удалённые и изменённые сообщения */

    public static boolean isSaveDeleted() {
        return prefs.getBoolean(KEY_SAVE_DELETED, false);
    }

    public static boolean isSaveEdited() {
        return prefs.getBoolean(KEY_SAVE_EDITED, false);
    }

    public static boolean isViewOnceMulti() {
        return prefs.getBoolean(KEY_VIEW_ONCE_MULTI, false);
    }

    public static void setSaveDeleted(boolean value) {
        put(KEY_SAVE_DELETED, value);
    }

    public static void setSaveEdited(boolean value) {
        put(KEY_SAVE_EDITED, value);
    }

    public static void setViewOnceMulti(boolean value) {
        put(KEY_VIEW_ONCE_MULTI, value);
    }

    /* ------------------------------------------------------------------ Бесплатная расшифровка (на устройстве) */

    public static boolean isFreeTranscription() {
        return prefs.getBoolean(KEY_FREE_TRANSCRIPTION, true);
    }

    public static void setFreeTranscription(boolean value) {
        put(KEY_FREE_TRANSCRIPTION, value);
    }

    /** Язык модели распознавания: "ru" или "en". */
    public static String getTranscriptionLang() {
        return prefs.getString(KEY_TRANSCRIPTION_LANG, "ru");
    }

    public static void setTranscriptionLang(String value) {
        prefs.edit().putString(KEY_TRANSCRIPTION_LANG, value).apply();
    }

    public static final String KEY_FREE_TRANSCRIPTION = "ST_FreeTranscription";
    public static final String KEY_TRANSCRIPTION_LANG = "ST_TranscriptionLang";

    public static final String KEY_SAVE_DELETED = "ST_SaveDeleted";
    public static final String KEY_SAVE_EDITED = "ST_SaveEdited";
    public static final String KEY_VIEW_ONCE_MULTI = "ST_ViewOnceMulti";
}
