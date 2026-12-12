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

package uz.unnarsx.cherrygram.core.memory;

import java.util.ArrayList;
import java.util.List;

public class MemoryStressTest {

    private static final List<byte[]> memoryLeakList = new ArrayList<>();

    public static void fillHeapToTriggerMonitor() {
        new Thread(() -> {
            try {
                while (true) {
                    byte[] chunk = new byte[20 * 1024 * 1024];
                    memoryLeakList.add(chunk);

                    Thread.sleep(500);
                }
            } catch (OutOfMemoryError e) {
                e.printStackTrace();
            } catch (InterruptedException e) {
                e.printStackTrace();
            }
        }).start();
    }
}
