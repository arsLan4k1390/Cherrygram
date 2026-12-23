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

package uz.unnarsx.cherrygram.chats.ui;

public class AnimUtils {

    public static float spring(float t, float response, float damping) {
        return t > 0f ? 1f : 0f;
    }

    public static long springDuration(float response, float damping) {
        return 250;
    }

    public static long getAnimDuration(long duration) {
        return duration;
    }

}
