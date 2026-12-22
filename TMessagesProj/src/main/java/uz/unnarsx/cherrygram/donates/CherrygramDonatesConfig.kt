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

package uz.unnarsx.cherrygram.donates

import android.widget.Toast
import org.json.JSONObject
import org.telegram.messenger.AndroidUtilities
import org.telegram.messenger.ApplicationLoader
import org.telegram.messenger.NotificationCenter
import org.telegram.messenger.UserConfig
import org.telegram.messenger.Utilities
import uz.unnarsx.cherrygram.core.CherrygramLogger
import uz.unnarsx.cherrygram.core.configs.CherrygramCoreConfig
import uz.unnarsx.cherrygram.core.configs.CherrygramDebugConfig
import uz.unnarsx.cherrygram.donates.SSLUtils.openSecureConnection
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean

object CherrygramDonatesConfig {

    /** Keys start */
    const val VISA_USD = "visa_usd"
    const val MASTERCARD = "mastercard"
    const val DONATIONALERTS = "donationalerts"

    const val ALFABANK = "alfabank"
    const val VTB = "vtb"
    const val SBER = "sber"
    const val MIR = "mir"
    const val TBANK = "tbank"
    const val YOOMONEY = "yoomoney"
    const val BOOSTY = "boosty"

    const val HUMO = "humo"
    const val UZCARD = "uzcard"
    const val UZCARD_MIR = "uzcard_mir"

    const val TONKEEPER_TON = "tonkeeper_ton"
    const val TONKEEPER_USDT = "tonkeeper_usdt"

    const val WALLET_TON = "wallet_ton"
    const val WALLET_USDT = "wallet_usdt"
    const val WALLET_BTC = "wallet_btc"

    const val BINANCE_ID = "binance_id"
    const val BINANCE_BTC = "binance_btc"
    const val BINANCE_ETH = "binance_eth"
    const val BINANCE_USDT = "binance_usdt"
    /** Keys finish */

    private const val MINUTE = 60 * 1000L
    private const val HOUR = 60 * MINUTE

    private val REFRESH_INTERVAL = if (CherrygramCoreConfig.isDevBuild()) 30 * MINUTE else 3 * HOUR

    private const val FILE_NAME = "donates_config.json"
    private val REMOTE_URLS = listOf(
        "https://gitlab.com/arsLan4k1390/Cherrygram-IDS/-/raw/main/donates_config.json?inline=false",
        "https://raw.githubusercontent.com/arsLan4k1390/Cherrygram-IDS/main/donates_config.json",
        "https://cdn.jsdelivr.net/gh/arsLan4k1390/Cherrygram-IDS@main/donates_config.json"
    )

    private class Entry(val value: String, val show: Boolean)

    private val defaults = mapOf(
        VISA_USD to Entry("4278310028377794", true),
        MASTERCARD to Entry("5397170005511325", true),
        DONATIONALERTS to Entry("https://dalink.to/cherrygram", false),

        ALFABANK to Entry("4278310028377794", true),
        VTB to Entry("9860100128256904", true),
        SBER to Entry("2204120134366927", true),
        MIR to Entry("2204120134366927", false),
        TBANK to Entry("9860100128256904", true),
        YOOMONEY to Entry("4100116983696293", false),
        BOOSTY to Entry("https://boosty.to/cherrygram/donate", true),

        HUMO to Entry("9860601101907777", true),
        UZCARD to Entry("5614683588301333", true),
        UZCARD_MIR to Entry("5614683516520707", false),

        TONKEEPER_TON to Entry("UQBG--q68OfxTQNE_-wcWIWTWxSSL1GxYGUW75CyrTrTUUCT", true),
        TONKEEPER_USDT to Entry("UQBG--q68OfxTQNE_-wcWIWTWxSSL1GxYGUW75CyrTrTUUCT", true),

        WALLET_TON to Entry("UQCK2zt2pHa9ag-lUFTCuvsxW4lqPmkX6eSYFhS5xCKBwKAN", true),
        WALLET_USDT to Entry("UQCK2zt2pHa9ag-lUFTCuvsxW4lqPmkX6eSYFhS5xCKBwKAN", true),
        WALLET_BTC to Entry("bc1ql4f7nuxv44y6tc72zy5z4h2sucqzk93nnmpyrl", true),

        BINANCE_ID to Entry("220943480", true),
        BINANCE_BTC to Entry("1Pr6GqqWakgKWW1nDjVyHUYo1AcWbSN453", true),
        BINANCE_ETH to Entry("0xa8392346f426443ef7e3d98047bace6dbcc0e7d8", CherrygramCoreConfig.isDevBuild()),
        BINANCE_USDT to Entry("TKnPT5rojMf851ejov2Xu4pxKcMfSh4Ws9", true)
    )

    @Volatile
    private var config = JSONObject()

    @Volatile
    private var cacheLoaded = false

    private val refreshing = AtomicBoolean(false)

    /** Getters start */
    @JvmStatic
    fun getValue(key: String): String {
        ensureCacheLoaded()
        val entry = config.optJSONObject(key)
        if (entry != null && entry.has("value")) {
            return entry.optString("value").trim()
        }
        return defaults[key]?.value ?: ""
    }

    @JvmStatic
    fun isShown(key: String): Boolean {
        ensureCacheLoaded()
        val entry = config.optJSONObject(key)
        val show = if (entry != null && entry.has("show")) {
            entry.optBoolean("show", true)
        } else {
            defaults[key]?.show ?: false
        }
        return show && getValue(key).isNotEmpty()
    }
    /** Getters finish */

    @JvmStatic
    fun refresh(force: Boolean) {
        if (!force && !isCacheExpired()) return

        Utilities.globalQueue.postRunnable {
            if (refreshBlocking(force)) {
                AndroidUtilities.runOnUIThread {
                    NotificationCenter.getInstance(UserConfig.selectedAccount)
                        .postNotificationName(NotificationCenter.cgDonatesLoaded)
                }
            }
        }
    }

    @JvmStatic
    fun refreshBlocking(force: Boolean): Boolean {
        if (!force && !isCacheExpired()) return false
        if (!refreshing.compareAndSet(false, true)) return false

        return try {
            download()
            showToast("Loaded remote donates config")
            true
        } catch (e: Exception) {
            CherrygramLogger.e(e)
            showToast("Error loading donates config, using cache")
            false
        } finally {
            refreshing.set(false)
        }
    }

    private fun cacheFile() = File(ApplicationLoader.applicationContext.filesDir, FILE_NAME)

    private fun isCacheExpired(): Boolean {
        val file = cacheFile()
        return !file.exists() || System.currentTimeMillis() - file.lastModified() > REFRESH_INTERVAL
    }

    private fun ensureCacheLoaded() {
        if (cacheLoaded) return
        synchronized(this) {
            if (cacheLoaded) return
            try {
                val file = cacheFile()
                if (file.exists()) {
                    val text = file.readText()
                    if (text.isNotBlank()) config = JSONObject(text)
                }
            } catch (e: Exception) {
                CherrygramLogger.e(e)
                config = JSONObject()
            }
            cacheLoaded = true
        }
    }

    private fun download() {
        var lastException: Exception? = null

        for (url in REMOTE_URLS) {
            try {
                val json = downloadFromUrl(url)
                saveToCache(json.toString())
                config = json
                cacheLoaded = true
                CherrygramLogger.d { "Donates config loaded from: $url" }
                return
            } catch (e: Exception) {
                CherrygramLogger.w { "Failed to load donates config from: $url" }
                lastException = e
            }
        }

        throw lastException ?: IOException("No donates config source available")
    }

    private fun downloadFromUrl(url: String): JSONObject {
        val connection = openSecureConnection(URL(url))
            ?: throw IOException("Unable to open connection: $url")

        try {
            connection.instanceFollowRedirects = true

            if (connection.responseCode != HttpURLConnection.HTTP_OK) {
                throw IOException("HTTP ${connection.responseCode} (${connection.responseMessage})")
            }

            val text = connection.inputStream.bufferedReader().use { it.readText() }
            if (text.isBlank()) throw IOException("Donates config is empty")

            val json = JSONObject(text)
            if (json.length() == 0) throw IOException("Donates config JSON is empty")

            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun saveToCache(text: String) {
        val file = cacheFile()
        val tempFile = File(file.parentFile, "$FILE_NAME.tmp")
        tempFile.writeText(text)
        if (!tempFile.renameTo(file)) {
            file.delete()
            if (!tempFile.renameTo(file)) throw IOException("Unable to replace donates config file")
        }
    }

    private fun showToast(text: String) {
        if (CherrygramCoreConfig.isDevBuild() || CherrygramDebugConfig.showRPCErrors) {
            AndroidUtilities.runOnUIThread {
                Toast.makeText(ApplicationLoader.applicationContext, text, Toast.LENGTH_SHORT).show()
            }
        }
    }

}
