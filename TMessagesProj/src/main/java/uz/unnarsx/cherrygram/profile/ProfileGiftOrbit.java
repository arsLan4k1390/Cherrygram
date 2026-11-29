package uz.unnarsx.cherrygram.profile;

/** Clockwise order of Telegram's six header anchors, not the order in the user's pinned list. */
public final class ProfileGiftOrbit {
    private static final int[] RING = {0, 1, 4, 3, 5, 2};
    private static final int[] INDEX = new int[RING.length];
    static { for (int i = 0; i < RING.length; i++) INDEX[RING[i]] = i; }
    public static final int SLOTS = RING.length;

    private ProfileGiftOrbit() {}

    public static int slot(int anchor, int steps) {
        return RING[Math.floorMod(INDEX[anchor] + steps, SLOTS)];
    }

    static int dragDirection(int anchor, float offset) {
        int nearest = slot(anchor, Math.round(offset));
        return nearest == 2 || nearest == 5 ? -1 : 1; // the bottom of the orbit travels the other way
    }

    static float drag(float initial, float dx, float touchSlop, float slotWidth) {
        float distance = Math.max(0f, Math.abs(dx) - touchSlop);
        return initial + Math.copySign(distance, dx) / Math.max(1f, slotWidth);
    }

    static int wrapped(float settled) { return Math.floorMod(Math.round(settled), SLOTS); }
}
