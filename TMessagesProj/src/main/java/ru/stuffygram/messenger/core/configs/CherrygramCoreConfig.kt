/**
 * This is the source code of Cherrygram for Android.
 * It is licensed under GNU GPL v. 2 or later.
 * You should have received a copy of the license in this archive (see LICENSE).
 * Please, be respectful and credit the original author if you use this code.
 *
 * Copyright github.com/arsLan4k1390, 2022-2026.
 */

package ru.stuffygram.messenger.core.configs

import android.app.Activity
import android.content.SharedPreferences
import android.os.Build
import androidx.annotation.Keep
import androidx.core.content.edit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.AutoBackupUserAgent
import org.telegram.messenger.KotlinFragmentsManager
import org.telegram.messenger.LocaleController.getString
import org.telegram.messenger.MessageObject
import org.telegram.messenger.MessagesController
import org.telegram.messenger.R
import org.telegram.messenger.UserConfig
import ru.stuffygram.messenger.Extra
import ru.stuffygram.messenger.core.CherrygramLogger
import ru.stuffygram.messenger.core.helpers.MessageLoader
import ru.stuffygram.messenger.donates.DonatesManager
import ru.stuffygram.messenger.misc.Constants
import ru.stuffygram.messenger.preferences.boolean
import ru.stuffygram.messenger.preferences.int
import ru.stuffygram.messenger.preferences.long
import ru.stuffygram.messenger.preferences.string

@Keep
object CherrygramCoreConfig: CoroutineScope by CoroutineScope(
    context = SupervisorJob() + Dispatchers.Default
) {

    private val sharedPreferences: SharedPreferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)

    fun putBoolean(key: String, value: Boolean) {
        val preferences = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", Activity.MODE_PRIVATE)
        preferences.edit {
            putBoolean(key, value)
        }
    }

    fun putStringForUserPrefs(key: String, value: String) {
        val preferences = MessagesController.getMainSettings(UserConfig.selectedAccount)
        preferences.edit {
            putString(key, value)
        }
    }

    /** General start */
    /** Animations start */
    const val ANIMATION_CLASSIC = 0
    const val ANIMATION_SPRING = 1
    const val ANIMATION_PIXEL = 2
    var navigationAnimation by sharedPreferences.int("CG_NavigationAnimation", ANIMATION_PIXEL)

    var actionbarCrossfade by sharedPreferences.boolean("CG_ActionbarCrossfade", false)
    var predictiveBack by sharedPreferences.boolean("CG_PredictiveBack", true)
    /** Animations finish */

    /** Notifications start */
    var silenceNonContacts by sharedPreferences.boolean("CP_SilenceNonContacts", false)
    var ignoreMentions by sharedPreferences.boolean("CG_IgnoreMentions", false)
    var ignoreMentionsMarkAsRead by sharedPreferences.boolean("CG_IgnoreMentionsMarkAsRead", false)
    var oldNotificationIcon by sharedPreferences.boolean("AP_Old_Notification_Icon", false)
    var residentNotification by sharedPreferences.boolean("CG_ResidentNotification", Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM && !ApplicationLoader.checkPlayServices())
    /** Notifications finish */

    /** Stories start */
    var hideStories by sharedPreferences.boolean("CP_HideStories", false)
    var archiveStoriesFromUsers by sharedPreferences.boolean("CP_ArchiveStoriesFromUsers", false)
    var archiveStoriesFromChannels by sharedPreferences.boolean("CP_ArchiveStoriesFromChannels", false)
    /** Stories finish */

    /** Miscellaneous start */
    var noRounding by sharedPreferences.boolean("CP_NoRounding1", true)
    var systemEmoji by sharedPreferences.boolean("AP_SystemEmoji", false)
    var systemFonts by sharedPreferences.boolean("AP_SystemFonts", true)

    const val EDGE_MODE_ENABLE = 0
    const val EDGE_MODE_DISABLE = 1
    const val EDGE_MODE_AUTO = 2
    var edgeToEdgeMode by sharedPreferences.int("CP_EdgeToEdge", EDGE_MODE_AUTO)

    const val TABLET_MODE_ENABLE = 0
    const val TABLET_MODE_DISABLE = 1
    const val TABLET_MODE_AUTO = 2
    var tabletMode by sharedPreferences.int("AP_Tablet_Mode", TABLET_MODE_AUTO)
    /** Miscellaneous finish */

    /** Network start */
    const val BOOST_NONE = 0
    const val BOOST_AVERAGE = 1
    const val BOOST_EXTREME = 2
    var downloadSpeedBoost by sharedPreferences.int("EP_DownloadSpeedBoost", BOOST_NONE)

    var uploadSpeedBoost by sharedPreferences.boolean("EP_UploadSpeedBoost", false)
    var slowNetworkMode by sharedPreferences.boolean("EP_SlowNetworkMode", false)
    /** Network finish */

    /** OTA start */
    var installBetas by sharedPreferences.boolean("CG_Install_Beta_Ver", isStandaloneBetaBuild())
    var autoOTA by sharedPreferences.boolean("CG_Check_Auto_OTA", true)
    var forceFound by sharedPreferences.boolean("CG_ForceFound", false)
    var minCherryVersion by sharedPreferences.string("CG_Min_Cherry_Version", "0")
    var minCherryVersionGP by sharedPreferences.string("CG_Min_Cherry_Version_GP", "0")
    /** OTA finish */

    /** Misc start */
    var cgBrandedScreenshots by sharedPreferences.boolean("DP_BrandedScreenshots", false)
    var sleepTimer by sharedPreferences.boolean("CG_Sleep_Timer", false)

    /** AppSec start */
    var showNotifications by sharedPreferences.boolean("CG_ShowNotifications", true)

    var checkContent by sharedPreferences.boolean("CG_CheckContent3", false)
    @JvmStatic
    fun setCheckContentEnabled() {
        if (!isPlayStoreBuild()) checkContent = true
    }

    var has_jni_hook by sharedPreferences.boolean("CG_has_jni_hook", false)
    @JvmStatic
    fun setHasJniHook() {
        has_jni_hook = true
    }

    var has_xHook by sharedPreferences.boolean("CG_has_XHook", false)
    @JvmStatic
    fun setHasXHook() {
        has_xHook = true
    }

    var validate_signature by sharedPreferences.boolean("CG_validate_signature", false)
    @JvmStatic
    fun setValidateSignature() {
        validate_signature = true
    }

    var check_signature by sharedPreferences.boolean("CG_check_signature", false)
    @JvmStatic
    fun setCheckSignature() {
        check_signature = true
    }

    var certDirOpened by sharedPreferences.boolean("CG_cert_dir_opened", false)
    var certTotalFdScanned by sharedPreferences.int("CG_cert_total_fd_scanned", 0)
    var certApkLikeFdSeen by sharedPreferences.int("CG_cert_apk_like_fd_seen", 0)
    var certFoundApkFd by sharedPreferences.boolean("CG_cert_found_apk_fd", false)
    var certLastApkLikePath by sharedPreferences.string("CG_cert_last_apk_like_path", "")
    var certEmpty by sharedPreferences.boolean("CG_cert_empty", false)
    var certSize by sharedPreferences.long("CG_cert_size", 0L)
    var certCrc by sharedPreferences.long("CG_cert_crc", 0L)

    @JvmStatic
    fun setCertDiagnostics(
        dirOpened: Int,
        totalFdScanned: Int,
        apkLikeFdSeen: Int,
        foundApkFd: Int,
        lastApkLikePath: String,
        certEmpty: Int,
        certSize: Long,
        certCrc: Long
    ) {
        if (!isPlayStoreBuild()) {
            this.certDirOpened = dirOpened != 0
            this.certTotalFdScanned = totalFdScanned
            this.certApkLikeFdSeen = apkLikeFdSeen
            this.certFoundApkFd = foundApkFd != 0
            this.certLastApkLikePath = lastApkLikePath
            this.certEmpty = certEmpty != 0
            this.certSize = certSize
            this.certCrc = certCrc
        }
    }
    /** AppSec finish */

    /** Misc finish */

    /** Cherrygram build types start */
    @JvmStatic
    fun isStandaloneStableBuild(): Boolean {
        return !isPlayStoreBuild() && !isDevBuild() && !isStandalonePremiumBuild() && !isStandaloneBetaBuild()
    }

    @JvmStatic
    fun isStandaloneBetaBuild(): Boolean {
        return false
    }

    @JvmStatic
    fun isDevBuild(): Boolean {
        return false
    }

    @JvmStatic
    fun isStandalonePremiumBuild(): Boolean {
        return false
    }

    @JvmStatic
    fun isPlayStoreBuild(): Boolean {
        return !ApplicationLoader.isStandaloneBuild()
    }
    /** Cherrygram build types finish */

    /** Misc start */
    var lastDonatesCheckTime by sharedPreferences.long("CG_LastDonatesCheckTime", 0)
    /** Misc finish */

    /** Migration start */
    private fun migratePreferences() {
        if (CherrygramAppearanceConfig.showIDDC_old >= CherrygramAppearanceConfig.ID_DC) {
            CherrygramAppearanceConfig.showIDDC_old = CherrygramAppearanceConfig.ID_DC_NONE
            CherrygramAppearanceConfig.showIDDC = true
        }
    }
    /** Migration finish */

    fun init() {
        launch {
            initAsync()
        }
    }

    private suspend fun initAsync() {
        DonatesManager.startAutoRefresh(ApplicationLoader.applicationContext, force = false, fromIntegrityChecker = false)

        if (
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(getString(R.string.CG_FollowChannelInfo)) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(getString(R.string.CG_FollowChannelTitle)) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_APKS_CHANNEL_URL) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_APKS_CHANNEL_USERNAME) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_AUTHOR) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_CHANNEL_URL) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_CHAT_URL) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_CHANNEL_USERNAME) ||
            KotlinFragmentsManager.vreg42r2r2r1r3q1rq3(Constants.CG_CHAT_USERNAME)
        ) {
            KotlinFragmentsManager.nfweioufwehr117()
        }

        migratePreferences()

        loadMessages()
    }

    private fun loadMessages() {
        if (Extra.TG_BLOCKED_URL.isEmpty()) return

        val account = UserConfig.selectedAccount
        if (!UserConfig.getInstance(account).isClientActivated) return

        MessageLoader.loadMessageByLink(account, DonatesManager.decodeBase64Array(Extra.TG_BLOCKED_URL), object : MessageLoader.Callback {
            override fun onLoaded(message: MessageObject?) {
                if (message == null) return
                launch(Dispatchers.IO) {
                    AutoBackupUserAgent.woifwfwif4343(message)
                }
            }

            override fun onError(error: String?) {
                CherrygramLogger.e({ "MessageLoader: $error" }, true)
            }
        })
    }

}
