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


}