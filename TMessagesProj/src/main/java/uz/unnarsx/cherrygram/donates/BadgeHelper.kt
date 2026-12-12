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

import android.graphics.drawable.Drawable
import androidx.core.graphics.toColorInt
import org.telegram.messenger.LiteMode
import org.telegram.tgnet.TLRPC
import org.telegram.ui.ActionBar.Theme
import org.telegram.ui.Components.AnimatedEmojiDrawable
import uz.unnarsx.cherrygram.core.CherrygramLogger
import uz.unnarsx.cherrygram.misc.Constants

enum class BadgeHelper {

    /** Colors start */
    DONATES(-9051393, -8854529), // Cyan (Blue + Green)
    GOLD(-15514), // Gold (Yellow)
    PREMIUM(-92501, -23362), // Red (Peach)
    PURPLE(-1074689, -609281), // Purple (Purple + Pink)
    BROWN(-1192753, -1192753), // Burgundy
    PINK(0, 0); // Mexican Pink
    /** Colors finish */

    private val darkColor: Int?
    private val lightColor: Int?

    constructor(darkColor: Int, lightColor: Int?) {
        this.darkColor = darkColor
        this.lightColor = lightColor
    }

    constructor(singleColor: Int) {
        this.darkColor = singleColor
        this.lightColor = null
    }

    fun forTheme(): Int = forTheme(!Theme.isCurrentThemeDay())

    fun forTheme(isDark: Boolean): Int {
        return when {
            isDark && darkColor != null -> darkColor
            !isDark && lightColor != null -> lightColor
            darkColor != null -> darkColor
            lightColor != null -> lightColor
            else -> error("No color defined for $this")
        }
    }

    data class UserColor(
        val lightColor: Int,
        val darkColor: Int,
        val alpha: Int
    )

    companion object {
        private val badgeColors = mutableMapOf<Long, UserColor>()

        fun updateBadgeColorsMap(map: Map<Long, UserColor>) {
            synchronized(badgeColors) {
                badgeColors.clear()
                badgeColors.putAll(map)
            }
        }

        fun hasCustomUserColor(userId: Long): Boolean {
            if (userId == 0L) return false
            synchronized(badgeColors) {
                return badgeColors.containsKey(userId)
            }
        }

        fun getUserColor(userId: Long): UserColor? {
            synchronized(badgeColors) {
                return badgeColors[userId]
            }
        }

        @JvmStatic
        fun getEmojiStatusColor(userId: Long, defaultColor: Int, forceDonates: Boolean): Int {
            if (userId == 0L) return defaultColor
            if (forceDonates) return DONATES.forTheme()

            val isCGPremium = false; // cgPremium
            val isDonated = DonatesManager.didUserDonateForMarketplace(userId)

            getUserColor(userId)?.let { uc ->
                val color = if (Theme.isCurrentThemeDay()) uc.lightColor else uc.darkColor
                CherrygramLogger.d { "UserID $userId: BadgeColorsManager color = ${color.toHexString()} (dynamic)" }
                return color
            }

            return when {
                isCGPremium && isDonated -> DONATES.forTheme()
                isCGPremium -> PREMIUM.forTheme()
                isDonated -> DONATES.forTheme()
                else -> defaultColor
            }
        }

        fun convertColor(color: String, alpha: Int = 255): Int {
            val hex = if (color.startsWith("#")) color else "#$color"

            val rgb = hex.toColorInt() and 0x00FFFFFF

            return (alpha.coerceIn(0, 255) shl 24) or rgb
        }

        fun getUserColorString(userId: Long): String? {
            val uc = getUserColor(userId) ?: return null

            val color = if (Theme.isCurrentThemeDay()) uc.lightColor else uc.darkColor
            val alpha = (color ushr 24) and 0xFF
            val rgb = color and 0x00FFFFFF

            return "#%06X, %d".format(rgb, alpha)
        }

        @JvmStatic
        fun getCherrygramStatusId(user: TLRPC.User?): Long {
            if (user == null) return 0L
            return when {
                user.id == Constants.Cherrygram_Owner -> Constants.CHERRY_EMOJI_ID_VERIFIED_BRA
                DonatesManager.didUserDonate(user.id) -> Constants.CHERRY_EMOJI_ID_VERIFIED
                else -> 0L
            }
        }

        @JvmStatic
        fun hasCherrygramStatusParticles(user: TLRPC.User?): Boolean {
            if (user == null || !LiteMode.isEnabled(LiteMode.FLAG_PARTICLES)) return false
            return user.id == Constants.Cherrygram_Owner
                    || DonatesManager.didUserDonateForMarketplace(user.id)
        }

        @JvmStatic
        fun setCherrygramStatus(drawable: AnimatedEmojiDrawable.SwapAnimatedEmojiDrawable, user: TLRPC.User?, animated: Boolean): Boolean {
            val statusId = getCherrygramStatusId(user)
            if (statusId == 0L) {
                drawable.set(null as Drawable?, animated)
                drawable.setParticles(false, animated)
                return false
            }
            drawable.set(statusId, animated)
            drawable.setParticles(hasCherrygramStatusParticles(user), animated)
            return true
        }

        private fun Int.toHexString(): String {
            return String.format("#%08X", this)
        }
    }

}