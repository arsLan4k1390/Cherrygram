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

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import androidx.annotation.Keep
import com.google.firebase.crashlytics.FirebaseCrashlytics
import androidx.core.content.edit
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NativeLoader
import org.telegram.tgnet.TLRPC
import uz.unnarsx.cherrygram.chats.helpers.ChatsHelper2
import uz.unnarsx.cherrygram.core.configs.CherrygramAppearanceConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramMessagesConfig
import java.io.File
import java.util.zip.ZipEntry
import java.util.zip.ZipFile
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
        try {
            crashlytics.setCustomKey("event_type", "non_fatal")
            crashlytics.recordException(e)
        } finally {
            clearEventKeys()
        }
    }

    fun logToCrashlytics(context: Context?, userId: Long) {
        val context = context ?: ApplicationLoader.applicationContext

        val prefs = context.getSharedPreferences("security", Context.MODE_PRIVATE)

        val key = "tamper_count_$userId"
        val count = prefs.getInt(key, 0) + 1

        prefs.edit {
            putInt(key, count)
        }

        try {
            crashlytics.setUserId(userId.toString())
            crashlytics.setCustomKey("tamper_count", count)
            crashlytics.setCustomKey("userId", userId.toString())
            crashlytics.setCustomKey("publicName", "@" + ChatsHelper2.getActiveUsername(userId))

            crashlytics.setCustomKey("sv_checkContent", CherrygramCoreConfig.checkContent)
            crashlytics.setCustomKey("sv_validate_signature", CherrygramCoreConfig.validate_signature)
            crashlytics.setCustomKey("sv_check_signature", CherrygramCoreConfig.check_signature)
            crashlytics.setCustomKey("sv_unknown", CherrygramCoreConfig.signatureUnknown)

            crashlytics.setCustomKey("cert_dir_opened", CherrygramCoreConfig.certDirOpened)
            crashlytics.setCustomKey("cert_total_fd_scanned", CherrygramCoreConfig.certTotalFdScanned)
            crashlytics.setCustomKey("cert_apk_like_fd_seen", CherrygramCoreConfig.certApkLikeFdSeen)
            crashlytics.setCustomKey("cert_found_apk_fd", CherrygramCoreConfig.certFoundApkFd)
            crashlytics.setCustomKey("cert_last_apk_like_path", CherrygramCoreConfig.certLastApkLikePath)
            crashlytics.setCustomKey("cert_empty", CherrygramCoreConfig.certEmpty)
            crashlytics.setCustomKey("cert_size", CherrygramCoreConfig.certSize)
            crashlytics.setCustomKey("cert_crc", CherrygramCoreConfig.certCrc)
            crashlytics.setCustomKey("cert_own_apk_path", CherrygramCoreConfig.certOwnApkPath)

            crashlytics.setCustomKey("ios_msg_menu_enabled", CherrygramMessagesConfig.blurMessageMenuBackground)
            crashlytics.setCustomKey("ios_msg_menu_albums", CherrygramMessagesConfig.msgMenuShowWholeAlbum)
            crashlytics.setCustomKey("ios_msg_menu_long_press", CherrygramMessagesConfig.msgMenuOpenByLongPress)
            crashlytics.setCustomKey("compact_msg_menu_enabled", CherrygramMessagesConfig.msgMenuItemsCompactView)
            crashlytics.setCustomKey("folders_at_bottom_enabled", CherrygramAppearanceConfig.foldersAtBottom)
            crashlytics.setCustomKey("message_filters_enabled", CherrygramMessagesConfig.enableMsgFilters)

            crashlytics.recordException(
                BlaBlaBlaDebug("tamper_detected")
            )
        } finally {
            clearEventKeys()
        }
    }

    fun logSyncToCrashlytics(userId: Long, feature: String, source: Int, accounts: String = "") {
        val prefs = ApplicationLoader.applicationContext.getSharedPreferences("security", Context.MODE_PRIVATE)

        val key = "sync_count_$userId"
        val count = prefs.getInt(key, 0) + 1

        prefs.edit {
            putInt(key, count)
        }

        try {
            crashlytics.setUserId(userId.toString())
            crashlytics.setCustomKey("sync_count", count)
            crashlytics.setCustomKey("userId", userId.toString())
            crashlytics.setCustomKey("publicName", "@" + ChatsHelper2.getActiveUsername(userId))
            crashlytics.setCustomKey("sync_feature", feature)
            crashlytics.setCustomKey("sync_source", source)
            crashlytics.setCustomKey("sync_accounts", accounts)
            crashlytics.setCustomKey("buildDate", CGResourcesHelper.getBuildDate())
            crashlytics.setCustomKey("flavor", CGResourcesHelper.getBuildType())

            crashlytics.recordException(
                ConfigSyncDebug("config_sync")
            )
        } finally {
            clearEventKeys()
        }
    }

    fun logNativeLoadFailure(context: Context, error: Throwable) {
        fun key(name: String, value: String) = crashlytics.setCustomKey(name, value.take(1000))
        fun safe(block: () -> String): String = try { block() } catch (t: Throwable) { "error: $t" }

        val info = context.applicationInfo

        val device = "sdk=${Build.VERSION.SDK_INT}, ${Build.MANUFACTURER} ${Build.MODEL}"
        val abis = safe {
            "supported=${Build.SUPPORTED_ABIS.joinToString()}, cpu_abi=${Build.CPU_ABI}, " +
                    "os.arch=${System.getProperty("os.arch")}, loaderFolder=${NativeLoader.getAbiFolder()}"
        }
        val installer = safe {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                context.packageManager.getInstallSourceInfo(context.packageName).let { "installing=${it.installingPackageName}, initiating=${it.initiatingPackageName}" }
            } else {
                @Suppress("DEPRECATION")
                "installer=${context.packageManager.getInstallerPackageName(context.packageName)}"
            }
        }
        val extractNativeLibs = safe { ((info.flags and ApplicationInfo.FLAG_EXTRACT_NATIVE_LIBS) != 0).toString() }
        val libDir = safe {
            val dir = File(info.nativeLibraryDir)
            "${dir.absolutePath} exists=${dir.exists()} files=[" +
                    (dir.listFiles()?.joinToString { "${it.name}:${it.length()}" } ?: "null") + "]"
        }
        val apks = listOf(info.sourceDir) + (info.splitSourceDirs?.toList() ?: emptyList())
        val apkLibs = apks.joinToString(" | ") { path ->
            val entries = safe {
                ZipFile(path).use { zip ->
                    zip.entries().asSequence()
                        .filter { it.name.startsWith("lib/") && it.name.contains("tmessages") }
                        .joinToString { "${it.name}:${it.size}:${if (it.method == ZipEntry.STORED) "stored" else "deflated"}" }
                }
            }
            "${File(path).name} [$entries]"
        }
        val loaderLog = NativeLoader.log.toString()

        key("native_device", device)
        key("native_abis", abis)
        key("native_installer", installer)
        key("native_extract_libs", extractNativeLibs)
        key("native_lib_dir", libDir)
        key("native_apk_libs", apkLibs)
        key("native_loader_log", loaderLog)

        logAsNonFatal(RuntimeException(
            "Native library not loaded" +
                    "\ndevice: $device" +
                    "\nabis: $abis" +
                    "\ninstaller: $installer" +
                    "\nextractNativeLibs: $extractNativeLibs" +
                    "\nlibDir: $libDir" +
                    "\napks: $apkLibs" +
                    "\nloader log:\n$loaderLog",
            error
        ))
    }

    private fun clearEventKeys() {
        crashlytics.setCustomKey("event_type", "")
        crashlytics.setCustomKey("tamper_count", 0)
        crashlytics.setCustomKey("premium_share_count", 0)
        crashlytics.setCustomKey("optionType", "")
        crashlytics.setCustomKey("sync_count", 0)
        crashlytics.setCustomKey("sync_feature", "")
        crashlytics.setCustomKey("sync_source", 0)
        crashlytics.setCustomKey("sync_accounts", "")

        crashlytics.setCustomKey("sv_checkContent", false)
        crashlytics.setCustomKey("sv_has_jni_hook", false)
        crashlytics.setCustomKey("sv_has_xhook", false)
        crashlytics.setCustomKey("sv_validate_signature", false)
        crashlytics.setCustomKey("sv_check_signature", false)
        crashlytics.setCustomKey("sv_unknown", false)

        crashlytics.setCustomKey("cert_dir_opened", false)
        crashlytics.setCustomKey("cert_total_fd_scanned", 0)
        crashlytics.setCustomKey("cert_apk_like_fd_seen", 0)
        crashlytics.setCustomKey("cert_found_apk_fd", false)
        crashlytics.setCustomKey("cert_last_apk_like_path", "")
        crashlytics.setCustomKey("cert_empty", false)
        crashlytics.setCustomKey("cert_size", 0L)
        crashlytics.setCustomKey("cert_crc", 0L)
        crashlytics.setCustomKey("cert_own_apk_path", "")

        crashlytics.setCustomKey("ios_msg_menu_enabled", false)
        crashlytics.setCustomKey("ios_msg_menu_albums", false)
        crashlytics.setCustomKey("ios_msg_menu_long_press", false)
        crashlytics.setCustomKey("compact_msg_menu_enabled", false)
        crashlytics.setCustomKey("folders_at_bottom_enabled", false)
        crashlytics.setCustomKey("message_filters_enabled", false)
    }

    class BlaBlaBlaDebug(message: String) : Exception(message) {
        init {
            stackTrace = arrayOf(
                StackTraceElement("uz.unnarsx.cherrygram.CGTamper", "report", "CGTamper.kt", 1)
            )
        }
    }

    @Keep
    class ConfigSyncDebug(message: String) : Exception(message) {
        init {
            stackTrace = arrayOf(
                StackTraceElement("uz.unnarsx.cherrygram.CGConfigSync", "report", "CGConfigSync.kt", 1)
            )
        }
    }

}