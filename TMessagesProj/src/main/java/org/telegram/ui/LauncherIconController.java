package org.telegram.ui;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.Theme;

import ru.stuffygram.messenger.core.configs.CherrygramAppearanceConfig;

public class LauncherIconController {
    public static void tryFixLauncherIconIfNeeded() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return;
            }
        }

        setIcon(LauncherIcon.STUFFYGRAM);
    }

    public static boolean isEnabled(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        int i = ctx.getPackageManager().getComponentEnabledSetting(icon.getComponentName(ctx));
        return i == PackageManager.COMPONENT_ENABLED_STATE_ENABLED || i == PackageManager.COMPONENT_ENABLED_STATE_DEFAULT && icon == LauncherIcon.STUFFYGRAM;
    }

    public static void setIcon(LauncherIcon icon) {
        Context ctx = ApplicationLoader.applicationContext;
        PackageManager pm = ctx.getPackageManager();
        for (LauncherIcon i : LauncherIcon.values()) {
            pm.setComponentEnabledSetting(i.getComponentName(ctx), i == icon ? PackageManager.COMPONENT_ENABLED_STATE_ENABLED :
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP);
        }
        applySplashTheme(LaunchActivity.instance, icon);
    }

    public enum LauncherIcon {
        STUFFYGRAM("StuffygramIcon", R.drawable.glass_paper_plane_launcher, 0, R.string.AppIconStuffygramDefault, R.style.Theme_CG_Splash_Base_Light, R.style.Theme_CG_Splash_Base_Night),
        SUNSET("StuffygramIconSunset", R.drawable.stuffygram_icon_sunset, 0, R.string.AppIconStuffygramSunset, R.style.Theme_CG_Splash_Stuffygram_Sunset_Light, R.style.Theme_CG_Splash_Stuffygram_Sunset_Night),
        LILAC("StuffygramIconLilac", R.drawable.stuffygram_icon_lilac, 0, R.string.AppIconStuffygramLilac, R.style.Theme_CG_Splash_Stuffygram_Lilac_Light, R.style.Theme_CG_Splash_Stuffygram_Lilac_Night),
        PALMS("StuffygramIconPalms", R.drawable.stuffygram_icon_palms, 0, R.string.AppIconStuffygramPalms, R.style.Theme_CG_Splash_Stuffygram_Palms_Light, R.style.Theme_CG_Splash_Stuffygram_Palms_Night),
        WINTER("StuffygramIconWinter", R.drawable.stuffygram_icon_winter, 0, R.string.AppIconStuffygramWinter, R.style.Theme_CG_Splash_Stuffygram_Winter_Light, R.style.Theme_CG_Splash_Stuffygram_Winter_Night),

        PREMIUM("PremiumIcon", R.drawable.icon_3_background_sa, R.mipmap.icon_3_foreground, R.string.AppIconPremium, R.style.Theme_CG_Splash_Premium_Light, R.style.Theme_CG_Splash_Premium_Night, true),
        TURBO("TurboIcon", R.drawable.icon_5_background_sa, R.mipmap.icon_5_foreground, R.string.AppIconTurbo, R.style.Theme_CG_Splash_Turbo_Light, R.style.Theme_CG_Splash_Turbo_Night, true),
        NOX("NoxIcon", R.mipmap.icon_2_background_sa, R.drawable.icon_foreground, R.string.AppIconNox, R.style.Theme_CG_Splash_Nox_Light, R.style.Theme_CG_Splash_Nox_Night, true);

        public final String key;
        public final int background;
        public final int foreground;
        public final int title;
        public final boolean premium;

        private ComponentName componentName;

        public ComponentName getComponentName(Context ctx) {
            if (componentName == null) {
                componentName = new ComponentName(ctx.getPackageName(), "ru.stuffygram.messenger." + key);
            }
            return componentName;
        }

        LauncherIcon(String key, int background, int foreground, int title, int splashThemeLight, int splashThemeNight) {
            this(key, background, foreground, title, splashThemeLight, splashThemeNight, false);
        }

        LauncherIcon(String key, int background, int foreground, int title, int splashThemeLight, int splashThemeNight, boolean premium) {
            this.key = key;
            this.background = background;
            this.foreground = foreground;
            this.title = title;
            this.splashThemeLight = splashThemeLight;
            this.splashThemeNight = splashThemeNight;
            this.premium = premium;
        }

        /** Cherrygram start */
        public final int splashThemeLight;
        public final int splashThemeNight;
        /** Cherrygram finish */
    }

    /** Cherrygram start */
    private static int appliedSplashTheme;

    public static LauncherIcon getCurrentIcon() {
        for (LauncherIcon icon : LauncherIcon.values()) {
            if (isEnabled(icon)) {
                return icon;
            }
        }
        return LauncherIcon.STUFFYGRAM;
    }

    public static void applySplashTheme(Activity activity, LauncherIcon icon) {
        if (Build.VERSION.SDK_INT < 33 || activity == null) return;
        boolean dark = Theme.getActiveTheme() != null && Theme.getActiveTheme().isDark();
        int theme = CherrygramAppearanceConfig.INSTANCE.getIconBasedSplash() ? (dark ? icon.splashThemeNight : icon.splashThemeLight) : 0;
        if (theme == 0) {
            theme = dark ? R.style.Theme_CG_Splash_Base_Night : R.style.Theme_CG_Splash_Base_Light;
        }
        if (theme == appliedSplashTheme) return;
        try {
            activity.getSplashScreen().setSplashScreenTheme(theme);
            appliedSplashTheme = theme;
        } catch (Exception e) {
            FileLog.e(e);
        }
    }
    /** Cherrygram finish */

}