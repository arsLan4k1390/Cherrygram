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

package uz.unnarsx.cherrygram.core;

import android.app.Activity;
import android.os.Bundle;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.NotificationsController;
import org.telegram.messenger.SharedConfig;
import org.telegram.messenger.UserConfig;

public class LockAppActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        if (SharedConfig.passcodeHash.length() > 0) {
            ApplicationLoader.postInitApplication();

            SharedConfig.appLocked = true;
            SharedConfig.saveConfig();

            NotificationsController.getInstance(UserConfig.selectedAccount).showNotifications();
        }

        finishAndRemoveTask();
    }

}