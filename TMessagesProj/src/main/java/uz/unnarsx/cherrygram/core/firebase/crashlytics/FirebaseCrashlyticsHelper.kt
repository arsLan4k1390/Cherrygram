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

package uz.unnarsx.cherrygram.core.firebase.crashlytics

import com.google.firebase.crashlytics.FirebaseCrashlytics
import androidx.core.content.edit
import org.telegram.messenger.ApplicationLoader
import org.telegram.tgnet.TLRPC
import uz.unnarsx.cherrygram.chats.helpers.ChatsHelper2
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig
import uz.unnarsx.cherrygram.core.helpers.CGResourcesHelper

object FirebaseCrashlyticsHelper {

    private val crashlytics: FirebaseCrashlytics
        get() = FirebaseCrashlytics.getInstance()

    fun updateUser(user: TLRPC.User?) {
        if (user == null) {
            crashlytics.setUserId("")

            crashlytics.setCustomKey("userId", "")
            crashlytics.setCustomKey("publicName", "")

            return
        }

        crashlytics.setUserId(user.id.toString())

        crashlytics.setCustomKey("userId", user.id.toString())
        crashlytics.setCustomKey(
            "publicName",
            "@${ChatsHelper2.getActiveUsername(user.id)}"
        )
        crashlytics.setCustomKey("buildDate", CGResourcesHelper.getBuildDate())
        crashlytics.setCustomKey("flavor", CGResourcesHelper.getBuildType())

        crashlytics.setCustomKey("ios_msg_menu_enabled", CherrygramMessagesConfig.blurMessageMenuBackground)
        crashlytics.setCustomKey("ios_msg_menu_albums", CherrygramMessagesConfig.msgMenuShowWholeAlbum)
        crashlytics.setCustomKey("ios_msg_menu_long_press", CherrygramMessagesConfig.msgMenuOpenByLongPress)
        crashlytics.setCustomKey("compact_msg_menu_enabled", CherrygramMessagesConfig.msgMenuItemsCompactView)
        crashlytics.setCustomKey("folders_at_bottom_enabled", CherrygramAppearanceConfig.foldersAtBottom)
        crashlytics.setCustomKey("message_filters_enabled", CherrygramMessagesConfig.enableMsgFilters)
    }

    fun logAsNonFatal(e: Throwable) {
        crashlytics.recordException(e)
    }

}