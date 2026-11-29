package uz.unnarsx.cherrygram.profile;

import org.junit.Test;
import static org.junit.Assert.*;

public class ProfileGiftOrbitTest {
    @Test public void wrapsInBothDirectionsWithoutCollisionsOrCrossingTheAvatar() {
        int[] clockwise = {0, 1, 4, 3, 5, 2};
        for (int step = -13; step <= 13; step++) {
            boolean[] occupied = new boolean[6];
            for (int i = 0; i < 6; i++) {
                int slot = ProfileGiftOrbit.slot(clockwise[i], step);
                assertEquals(clockwise[Math.floorMod(i + step, 6)], slot);
                assertFalse(occupied[slot]);
                occupied[slot] = true;
            }
        }
    }

    @Test public void horizontalDragFollowsTheTouchedSideOfTheOrbit() {
        assertEquals(1, ProfileGiftOrbit.dragDirection(1, 0f)); // top left
        assertEquals(-1, ProfileGiftOrbit.dragDirection(5, 0f)); // bottom right
        assertEquals(-1, ProfileGiftOrbit.dragDirection(3, .8f)); // grabbed during right -> bottom right snap
    }

    @Test public void gestureIsContinuousFromAnInterruptedSettleAndReversibleThroughZero() {
        float start = -.25f;
        assertEquals(start, ProfileGiftOrbit.drag(start, 6, 8, 100), 0f);
        assertEquals(start, ProfileGiftOrbit.drag(start, -8, 8, 100), 0f);
        assertEquals(.25f, ProfileGiftOrbit.drag(start, 58, 8, 100), 0f);
        assertEquals(-.75f, ProfileGiftOrbit.drag(start, -58, 8, 100), 0f);
        assertEquals(5, ProfileGiftOrbit.wrapped(-.75f));
        assertEquals(0, ProfileGiftOrbit.wrapped(5.75f));
        assertEquals(4, ProfileGiftOrbit.wrapped(10));
    }
}
