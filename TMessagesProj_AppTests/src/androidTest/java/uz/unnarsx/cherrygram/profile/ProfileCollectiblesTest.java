package uz.unnarsx.cherrygram.profile;

import org.junit.Test;
import org.telegram.tgnet.TLRPC;
import org.telegram.tgnet.tl.TL_stars;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.*;

public class ProfileCollectiblesTest {
    private static TLRPC.TL_emojiStatusCollectible worn(long id) {
        TLRPC.TL_emojiStatusCollectible gift = new TLRPC.TL_emojiStatusCollectible();
        gift.collectible_id = id;
        gift.document_id = 123;
        return gift;
    }

    private static TL_stars.SavedStarGift pinned(long id) {
        TL_stars.SavedStarGift saved = new TL_stars.TL_savedStarGift();
        saved.gift = new TL_stars.TL_starGiftUnique();
        saved.gift.id = id;
        saved.pinned_to_top = true;
        return saved;
    }

    private static List<Long> header(TLRPC.EmojiStatus status, List<TL_stars.SavedStarGift> saved, boolean carousel) {
        List<Long> visible = new ArrayList<>();
        ProfileCollectibles.collect(status, saved, carousel, new HashSet<>(),
                gift -> visible.add(gift.collectible_id), gift -> visible.add(gift.id));
        return visible;
    }

    @Test public void wornIsVisibleWithoutAListAndOnlyOnceAmongPinnedGifts() {
        TLRPC.TL_emojiStatusCollectible gift = worn(7);
        assertEquals(Collections.singletonList(7L), header(gift, null, true));
        List<TL_stars.SavedStarGift> list = Arrays.asList(pinned(1), pinned(7), pinned(2), pinned(1));
        assertEquals(Arrays.asList(7L, 1L, 2L), header(gift, list, true));
        assertEquals(Arrays.asList(1L, 2L), header(gift, list, false));
        assertEquals(7L, list.get(1).gift.id); // collecting does not reorder the saved list
    }

    @Test public void expiredStatusDoesNotInventAGiftOrHideAnIndependentlyPinnedOne() {
        TLRPC.TL_emojiStatusCollectible expired = worn(3);
        expired.flags = 1;
        expired.until = 1;
        assertTrue(header(expired, null, true).isEmpty());
        assertEquals(Collections.singletonList(3L), header(expired, Collections.singletonList(pinned(3)), true));
        assertTrue(header(new TLRPC.TL_emojiStatus(), null, true).isEmpty());
    }

    @Test public void onlyVisiblePinnedUniqueGiftsFillTheRemainingFiveAnchors() {
        TL_stars.SavedStarGift hidden = pinned(10), notPinned = pinned(11), regular = pinned(12);
        hidden.unsaved = true;
        notPinned.pinned_to_top = false;
        regular.gift = new TL_stars.TL_starGift();
        List<TL_stars.SavedStarGift> list = Arrays.asList(hidden, notPinned, regular, pinned(1), pinned(2),
                pinned(3), pinned(4), pinned(5), pinned(6), pinned(7));
        assertEquals(Arrays.asList(9L, 1L, 2L, 3L, 4L, 5L), header(worn(9), list, true));
    }
}
