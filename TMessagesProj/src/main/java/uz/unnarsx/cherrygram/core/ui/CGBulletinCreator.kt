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

package uz.unnarsx.cherrygram.core.ui

import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.ContactsController
import org.telegram.messenger.LocaleController.formatString
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.PasskeysController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import org.telegram.tgnet.TLObject
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.AlertDialog
import org.telegram.ui.ActionBar.BaseFragment
import org.telegram.ui.Components.Bulletin
import org.telegram.ui.Components.BulletinFactory
import org.telegram.ui.LaunchActivity
import uz.unnarsx.cherrygram.core.configs.CherrygramExperimentalConfig
import uz.unnarsx.cherrygram.core.helpers.AppRestartHelper
import uz.unnarsx.cherrygram.preferences.CherrygramPreferencesNavigator

object CGBulletinCreator {

    fun createRestartBulletin(fragment: BaseFragment) {
        BulletinFactory.of(fragment).createSimpleBulletin(
            R.raw.chats_infotip,
            getString(R.string.CG_RestartToApply),
            getString(R.string.BotUnblock)
        ) {
            AppRestartHelper.restartApp(fragment.context)
        }.show()
    }

    fun createAppUpdateRestartDialog(context: Context, runnable: Runnable) {
        AndroidUtilities.runOnUIThread {
            AlertDialog.Builder(context)
                .setTitle(getString(R.string.AppUpdate).replace("Telegram", getString(R.string.CG_AppName)))
                .setMessage(getString(R.string.CG_RestartToApply))
                .setPositiveButton(
                    getString(R.string.AppUpdateNow)
                ) { dialog: AlertDialog?, which: Int ->
                    runnable.run()
                }
                .show()
        }
    }

    fun createAppRestartDialog(context: Context) {
        if (!CherrygramExperimentalConfig.oomHandlerPopup) return
        AndroidUtilities.runOnUIThread {
            AlertDialog.Builder(context)
                .setTitle(getString(R.string.CG_LowMemoryWarning))
                .setMessage(getString(R.string.CG_LowMemoryWarning_Desc))
                .setPositiveButton(
                    getString(R.string.CG_Restart)
                ) { dialog: AlertDialog?, which: Int ->
                    AppRestartHelper.restartApp(ApplicationLoader.applicationContext)
                }
                .show()
        }
    }

    fun createDebugSuccessBulletin(fragment: BaseFragment) {
        BulletinFactory.of(fragment)
            .createSuccessBulletin(getString(R.string.YourPasswordSuccess))
            .setDuration(Bulletin.DURATION_LONG)
            .show()
    }

    fun createRequireDonateBulletin(fragment: BaseFragment) {
        BulletinFactory.of(fragment).createSimpleBulletin(
            R.raw.cg_star_reaction,  // stars_topup // star_premium_2
            getString(R.string.DP_Donate_Exclusive),
            getString(R.string.DP_Donate_ExclusiveDesc),
            getString(R.string.MoreInfo)
        ) {
            CherrygramPreferencesNavigator.createDonate(fragment, !fragment.connectionsManager.isTestBackend)
        }.show()
    }

    fun createSwitchAccountBulletin(account: Int) {
        val nextAcc = UserConfig.getInstance(account).currentUser

        if (nextAcc is TLRPC.User) {
            AndroidUtilities.runOnUIThread({

                val activity = LaunchActivity.instance
                if (activity == null || activity.isFinishing || activity.isDestroyed) {
                    return@runOnUIThread
                }

                val accs = ArrayList<TLObject?>()
                accs.add(nextAcc)

                val text = AndroidUtilities.replaceTags(
                    formatString(
                        R.string.CG_SwitchedToAccount,
                        ContactsController.formatName(nextAcc.first_name, nextAcc.last_name)
                    )
                )

                BulletinFactory.global()
                    .createChatsBulletin(accs, text, null)
                    .setDuration(Bulletin.DURATION_SHORT)
                    .show()

                accs.clear()
            }, 200)
        }
    }

    @RequiresApi(Build.VERSION_CODES.P)
    fun createPasskeyBulletin(fragment: BaseFragment) {
        BulletinFactory.of(fragment).createSimpleBulletin(
            R.raw.passkey,
            getString(R.string.CG_PasskeyNoCredentialAvailable),
            getString(R.string.Settings)
        ) {
            PasskeysController.openSettings(fragment.getParentActivity())
        }.show()
    }

}
