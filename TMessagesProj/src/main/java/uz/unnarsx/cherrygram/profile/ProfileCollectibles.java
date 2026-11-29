package uz.unnarsx.cherrygram.profile;

import org.telegram.messenger.DialogObject;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;

import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/** Select header artwork from the profile peer's models. Do not synthesize or change any gift. */
public final class ProfileCollectibles {
    private ProfileCollectibles() {}

    public static void collect(TLRPC.EmojiStatus status, List<TL_stars.SavedStarGift> gifts, boolean carousel,
                               Set<Long> ids, Consumer<TLRPC.TL_emojiStatusCollectible> addWorn,
                               Consumer<TL_stars.TL_starGiftUnique> addPinned) {
        ids.clear();
        if (status instanceof TLRPC.TL_emojiStatusCollectible) {
            TLRPC.TL_emojiStatusCollectible worn = (TLRPC.TL_emojiStatusCollectible) status;
            if (!carousel) {
                ids.add(worn.collectible_id); // classic header already shows it by the name
            } else if (worn.collectible_id != 0 && DialogObject.getEmojiStatusDocumentId(worn) != 0) {
                ids.add(worn.collectible_id);
                addWorn.accept(worn);
            }
        }
        if (gifts == null) return;
        for (TL_stars.SavedStarGift saved : gifts) {
            if (carousel && ids.size() == ProfileGiftOrbit.SLOTS) break;
            if (saved != null && !saved.unsaved && saved.pinned_to_top && saved.gift instanceof TL_stars.TL_starGiftUnique
                    && saved.gift.id != 0 && ids.add(saved.gift.id)) {
                addPinned.accept((TL_stars.TL_starGiftUnique) saved.gift);
            }
        }
    }
}
