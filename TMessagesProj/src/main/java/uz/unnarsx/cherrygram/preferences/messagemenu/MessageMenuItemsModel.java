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

package uz.unnarsx.cherrygram.preferences.messagemenu;

import static org.telegram.messenger.LocaleController.getString;
import static uz.unnarsx.cherrygram.preferences.helpers.SettingsHelper.applyNewSpan;

import org.telegram.messenger.R;

import java.util.ArrayList;
import java.util.List;

import uz.unnarsx.cherrygram.chats.gemini.GeminiButtonsLayout;
import uz.unnarsx.cherrygram.chats.ui.MessageMenuCompactView;
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig;

public final class MessageMenuItemsModel {

    public static final int GROUP_REPLY = 0;
    public static final int GROUP_MEDIA = 1;
    public static final int GROUP_FORWARD = 2;
    public static final int GROUP_OTHER = 3;
    public static final int GROUPS_COUNT = 4;

    public interface Getter {
        boolean get();
    }

    public interface Setter {
        void set(boolean value);
    }

    public interface DefaultValue {
        boolean get();
    }

    public static final class Entry {
        public final int id;
        public final String key;
        public final int group;
        public final int iconRes;
        public final CharSequence title;
        private final Getter getter;
        private final Setter setter;
        private final DefaultValue defaultValue;

        Entry(int id, String key, int group, int iconRes, CharSequence title, Getter getter, Setter setter, DefaultValue defaultValue) {
            this.id = id;
            this.key = key;
            this.group = group;
            this.iconRes = iconRes;
            this.title = title;
            this.getter = getter;
            this.setter = setter;
            this.defaultValue = defaultValue;
        }

        public boolean isEnabled() {
            return getter.get();
        }

        public void setEnabled(boolean value) {
            setter.set(value);
        }

        public void toggle() {
            setter.set(!getter.get());
        }

        public boolean getDefault() {
            return defaultValue.get();
        }
    }

    private MessageMenuItemsModel() {
    }

    public static final String KEY_REPLY = "showReply";
    public static final String KEY_REPLY_DIRECTLY = "showReplyDirectly";
    public static final String KEY_REPLY_TIMECODE = "showReplyWithTimecode";
    public static final String KEY_SAVE_TO_GALLERY = "showSaveToGallery";
    public static final String KEY_COPY_PHOTO = "showCopyPhoto";
    public static final String KEY_COPY_PHOTO_STICKER = "showCopyPhotoAsSticker";
    public static final String KEY_SAVE_TO_DOWNLOADS = "showSaveToDownloads";
    public static final String KEY_SHARE = "showShare";
    public static final String KEY_OPEN_EXTERNAL = "openInExternalApp";
    public static final String KEY_CLEAR_CACHE = "showClearFromCache";
    public static final String KEY_FORWARD = "showForward";
    public static final String KEY_FORWARD_WO_AUTHOR = "showForwardWoAuthorship";
    public static final String KEY_SAVE_MESSAGE = "showSaveMessage";
    public static final String KEY_SAVE_FOR_NOTIFICATIONS = "showSaveForNotifications";
    public static final String KEY_GEMINI = "showGemini";
    public static final String KEY_VIEW_HISTORY = "showViewHistory";
    public static final String KEY_REPORT = "showReport";
    public static final String KEY_JSON = "showJSON";

    public static List<Entry> getEntries() {
        final CherrygramMessagesConfig c = CherrygramMessagesConfig.INSTANCE;
        final ArrayList<Entry> list = new ArrayList<>();
        int id = 100;

        list.add(new Entry(id++, KEY_REPLY, GROUP_REPLY, R.drawable.menu_reply, getString(R.string.Reply),
                c::getShowReply, c::setShowReply, () -> true));
        list.add(new Entry(id++, KEY_REPLY_DIRECTLY, GROUP_REPLY, R.drawable.msg_msgbubble3, applyNewSpan(getString(R.string.CG_ReplyDirectly)),
                c::getShowReplyDirectly, c::setShowReplyDirectly, () -> false));
        list.add(new Entry(id++, KEY_REPLY_TIMECODE, GROUP_REPLY, R.drawable.menu_reply, applyNewSpan(getString(R.string.CG_ReplyWithTimecode)),
                c::getShowReplyWithTimecode, c::setShowReplyWithTimecode, () -> true));

        list.add(new Entry(id++, KEY_SAVE_TO_GALLERY, GROUP_MEDIA, R.drawable.msg_gallery, getString(R.string.SaveToGallery),
                c::getShowSaveToGallery, c::setShowSaveToGallery, () -> true));
        list.add(new Entry(id++, KEY_COPY_PHOTO, GROUP_MEDIA, R.drawable.msg_copy, getString(R.string.CG_CopyPhoto),
                c::getShowCopyPhoto, c::setShowCopyPhoto, () -> true));
        list.add(new Entry(id++, KEY_COPY_PHOTO_STICKER, GROUP_MEDIA, R.drawable.msg_copy, getString(R.string.CG_CopyPhotoAsSticker),
                c::getShowCopyPhotoAsSticker, c::setShowCopyPhotoAsSticker, () -> true));
        list.add(new Entry(id++, KEY_SAVE_TO_DOWNLOADS, GROUP_MEDIA, R.drawable.msg_download, getString(R.string.SaveToDownloads),
                c::getShowSaveToDownloads, c::setShowSaveToDownloads, () -> true));
        list.add(new Entry(id++, KEY_SHARE, GROUP_MEDIA, R.drawable.msg_shareout, getString(R.string.ShareFile),
                c::getShowShare, c::setShowShare, () -> true));
        list.add(new Entry(id++, KEY_OPEN_EXTERNAL, GROUP_MEDIA, R.drawable.msg_openin, getString(R.string.OpenInExternalApp),
                c::getOpenInExternalApp, c::setOpenInExternalApp, () -> true));
        list.add(new Entry(id++, KEY_CLEAR_CACHE, GROUP_MEDIA, R.drawable.msg_clear, getString(R.string.CG_ClearFromCache),
                c::getShowClearFromCache, c::setShowClearFromCache, () -> true));

        list.add(new Entry(id++, KEY_FORWARD, GROUP_FORWARD, R.drawable.msg_forward, getString(R.string.Forward),
                c::getShowForward, c::setShowForward, () -> false));
        list.add(new Entry(id++, KEY_FORWARD_WO_AUTHOR, GROUP_FORWARD, R.drawable.msg_forward, getString(R.string.Forward) + " " + getString(R.string.CG_Without_Authorship),
                c::getShowForwardWoAuthorship, c::setShowForwardWoAuthorship, () -> false));
        list.add(new Entry(id++, KEY_SAVE_MESSAGE, GROUP_FORWARD, R.drawable.msg_saved, getString(R.string.CG_ToSaved),
                c::getShowSaveMessage, c::setShowSaveMessage, () -> false));

        list.add(new Entry(id++, KEY_SAVE_FOR_NOTIFICATIONS, GROUP_OTHER, R.drawable.msg_tone_add, getString(R.string.SaveForNotifications),
                c::getShowSaveForNotifications, c::setShowSaveForNotifications, () -> true));
        list.add(new Entry(id++, KEY_GEMINI, GROUP_OTHER, R.drawable.magic_stick_solar, getString(R.string.CP_GeminiAI_Header),
                c::getShowGemini, c::setShowGemini, GeminiButtonsLayout::geminiButtonsVisible));
        list.add(new Entry(id++, KEY_VIEW_HISTORY, GROUP_OTHER, R.drawable.msg_search, getString(R.string.AvatarPreviewSearchMessages),
                c::getShowViewHistory, c::setShowViewHistory, () -> true));
        list.add(new Entry(id++, KEY_REPORT, GROUP_OTHER, R.drawable.msg_report, getString(R.string.ReportChat),
                c::getShowReport, c::setShowReport, () -> true));
        list.add(new Entry(id, KEY_JSON, GROUP_OTHER, R.drawable.icon_json_solar, "JSON",
                c::getShowJSON, c::setShowJSON, () -> false));

        return list;
    }

    public static CharSequence getGroupTitle(int group) {
        return switch (group) {
            case GROUP_REPLY -> getString(R.string.Reply);
            case GROUP_MEDIA -> getString(R.string.SharedMediaTab2);
            case GROUP_FORWARD -> getString(R.string.Forward);
            default -> getString(R.string.LocalMiscellaneousCache);
        };
    }

    public static int countEnabled() {
        int count = 0;
        for (Entry entry : getEntries()) {
            if (entry.isEnabled()) count++;
        }
        return count;
    }

    public static int countAll() {
        return getEntries().size();
    }

    public static boolean isDefault() {
        for (Entry entry : getEntries()) {
            if (entry.isEnabled() != entry.getDefault()) return false;
        }
        return true;
    }

    public static void resetToDefaults() {
        for (Entry entry : getEntries()) {
            entry.setEnabled(entry.getDefault());
        }
    }

    public static final class DemoItem {
        public final String key;
        public final int iconRes;
        public final CharSequence title;
        public final boolean red;

        DemoItem(String key, int iconRes, CharSequence title, boolean red) {
            this.key = key;
            this.iconRes = iconRes;
            this.title = title;
            this.red = red;
        }
    }

    public static final class CompactIcon {
        public final int iconRes;
        public final boolean withDot;

        CompactIcon(int iconRes, boolean withDot) {
            this.iconRes = iconRes;
            this.withDot = withDot;
        }
    }

    public static List<DemoItem> buildTextMessageMenu(boolean compact) {
        final CherrygramMessagesConfig c = CherrygramMessagesConfig.INSTANCE;
        final ArrayList<DemoItem> items = new ArrayList<>();
        if (!compact && c.getShowReply()) {
            items.add(new DemoItem(KEY_REPLY, R.drawable.menu_reply, getString(R.string.Reply), false));
        }
        if (c.getShowReplyDirectly()) {
            items.add(new DemoItem(KEY_REPLY_DIRECTLY, R.drawable.msg_msgbubble3, getString(R.string.CG_ReplyDirectly), false));
        }
        if (!compact) {
            items.add(new DemoItem(null, R.drawable.msg_copy, getString(R.string.Copy), false));
        }
        if (c.getShowGemini()) {
            items.add(new DemoItem(KEY_GEMINI, R.drawable.magic_stick_solar, getString(R.string.CP_GeminiAI_Header), false));
        }
        if (!compact) {
            items.add(new DemoItem(null, R.drawable.msg_edit, getString(R.string.Edit), false));
        }
        items.add(new DemoItem(null, R.drawable.msg_pin, getString(R.string.PinMessage), false));
        if (!compact && c.getShowForward()) {
            items.add(new DemoItem(KEY_FORWARD, R.drawable.msg_forward, getString(R.string.Forward), false));
        }
        if (!compact && c.getShowForwardWoAuthorship()) {
            items.add(new DemoItem(KEY_FORWARD_WO_AUTHOR, R.drawable.msg_forward, getString(R.string.Forward) + " " + getString(R.string.CG_Without_Authorship), false));
        }
        if (c.getShowSaveMessage()) {
            items.add(new DemoItem(KEY_SAVE_MESSAGE, R.drawable.msg_saved, getString(R.string.CG_ToSaved), false));
        }
        if (c.getShowViewHistory()) {
            items.add(new DemoItem(KEY_VIEW_HISTORY, R.drawable.msg_search, getString(R.string.AvatarPreviewSearchMessages), false));
        }
        if (!compact && c.getShowJSON()) {
            items.add(new DemoItem(KEY_JSON, R.drawable.icon_json_solar, "JSON", false));
        }
        if (!compact) {
            items.add(new DemoItem(null, R.drawable.msg_delete, getString(R.string.Delete), true));
        }
        return items;
    }

    public static List<DemoItem> buildFullMenu() {
        final List<DemoItem> template = buildTemplate();
        if (!compactActive()) return template;
        final ArrayList<DemoItem> items = new ArrayList<>();
        for (DemoItem item : template) {
            if (!isInCompactRow(item)) items.add(item);
        }
        return items;
    }

    public static boolean isInCompactRow(DemoItem item) {
        if (item.key == null) return item.iconRes == R.drawable.msg_copy;
        return isCompactRowKey(item.key);
    }

    public static boolean isCompactRowKey(String key) {
        return switch (key) {
            case KEY_REPLY, KEY_REPLY_DIRECTLY, KEY_FORWARD, KEY_FORWARD_WO_AUTHOR, KEY_JSON -> true;
            default -> false;
        };
    }

    private static List<DemoItem> buildTemplate() {
        final ArrayList<DemoItem> items = new ArrayList<>();
        final List<Entry> entries = getEntries();

        addEntry(items, entries, KEY_REPLY);
        addEntry(items, entries, KEY_REPLY_DIRECTLY);
        addEntry(items, entries, KEY_REPLY_TIMECODE);
        items.add(new DemoItem(null, R.drawable.msg_copy, getString(R.string.Copy), false));
        addEntry(items, entries, KEY_GEMINI);

        addEntry(items, entries, KEY_COPY_PHOTO);
        addEntry(items, entries, KEY_COPY_PHOTO_STICKER);
        addEntry(items, entries, KEY_SAVE_TO_GALLERY);
        addEntry(items, entries, KEY_SAVE_TO_DOWNLOADS);
        addEntry(items, entries, KEY_SHARE);
        addEntry(items, entries, KEY_OPEN_EXTERNAL);
        addEntry(items, entries, KEY_SAVE_FOR_NOTIFICATIONS);

        items.add(new DemoItem(null, R.drawable.msg_pin, getString(R.string.PinMessage), false));
        addEntry(items, entries, KEY_FORWARD);
        addEntry(items, entries, KEY_FORWARD_WO_AUTHOR);
        addEntry(items, entries, KEY_SAVE_MESSAGE);

        addEntry(items, entries, KEY_VIEW_HISTORY);
        addEntry(items, entries, KEY_CLEAR_CACHE);
        addEntry(items, entries, KEY_JSON);
        addEntry(items, entries, KEY_REPORT);
        items.add(new DemoItem(null, R.drawable.msg_delete, getString(R.string.Delete), true));
        return items;
    }

    private static void addEntry(List<DemoItem> out, List<Entry> entries, String key) {
        for (Entry entry : entries) {
            if (entry.key.equals(key)) {
                out.add(new DemoItem(entry.key, entry.iconRes, entry.title, false));
                return;
            }
        }
    }

    public static boolean isDemoItemVisible(DemoItem item) {
        if (item.key == null) return true;
        for (Entry entry : getEntries()) {
            if (entry.key.equals(item.key)) return entry.isEnabled();
        }
        return true;
    }

    public static List<CompactIcon> buildCompactRow() {
        final CherrygramMessagesConfig c = CherrygramMessagesConfig.INSTANCE;
        final ArrayList<CompactIcon> icons = new ArrayList<>();
        if (c.getShowReply()) icons.add(new CompactIcon(R.drawable.menu_reply, c.getShowReplyDirectly()));
        icons.add(new CompactIcon(R.drawable.msg_copy, false));
        icons.add(new CompactIcon(R.drawable.msg_edit, false));
        if (c.getShowForward() || c.getShowForwardWoAuthorship()) {
            icons.add(new CompactIcon(R.drawable.msg_forward, c.getShowForwardWoAuthorship()));
        }
        if (c.getShowJSON()) icons.add(new CompactIcon(R.drawable.icon_json_solar, false));
        return icons;
    }

    public static List<CompactIcon> buildShowcaseCompactRow() {
        return List.of(
                new CompactIcon(R.drawable.menu_reply, true),
                new CompactIcon(R.drawable.msg_copy, true),
                new CompactIcon(R.drawable.msg_edit, false),
                new CompactIcon(R.drawable.msg_forward, true)
        );
    }

    public static List<DemoItem> buildShowcaseMenu(boolean compact) {
        final ArrayList<DemoItem> items = new ArrayList<>();
        if (!compact) {
            items.add(new DemoItem(null, R.drawable.menu_reply, getString(R.string.Reply), false));
            items.add(new DemoItem(null, R.drawable.msg_copy, getString(R.string.Copy), false));
        }
        items.add(new DemoItem(null, R.drawable.msg_pin, getString(R.string.PinMessage), false));
        items.add(new DemoItem(null, R.drawable.msg_saved, getString(R.string.CG_ToSaved), false));
        if (!compact) {
            items.add(new DemoItem(null, R.drawable.msg_delete, getString(R.string.Delete), true));
        }
        return items;
    }

    public static boolean compactActive() {
        return MessageMenuCompactView.allowCompactStyle();
    }

}