package org.telegram.ui.Components.blur3;

import org.telegram.messenger.AndroidUtilities;

/**
 * Cherrygram: параметры «Liquid Glass» в духе iOS 26. Все числа — дефолты, их можно менять здесь, шейдер
 * ({@code res/raw/liquid_glass_shader.agsl}) переписывать не нужно: он читает их как uniform'ы через
 * {@link LiquidGlassEffect}.
 *
 * Единицы: dp там, где так подписано, остальное — множители (1.0 = нейтрально).
 */
public final class LiquidGlassConfig {

    private LiquidGlassConfig() {}

    /** Держать «Liquid Glass» включённым, что бы ни говорил LiteMode (пресеты средних/слабых устройств и перенос
     *  настроек со старых версий его выключают). Линза при этом рисуется только на Android 13+. */
    public static boolean forceLiquidGlass = true;

    /** Линза (преломление) на любом стекле, а не только там, где экран разрешил её сам. */
    public static boolean lensEverywhere = true;

    /** Сила преломления: множитель к интенсивности, которую просит само стекло. */
    public static float refraction = 1.35f;
    /** Коэффициент преломления стекла (как у стекла ~1.5). */
    public static float refractionIndex = 1.5f;
    /** Толщина стекла (ширина линзы по краю), dp; 0 — как у самого стекла. */
    public static float thicknessDp = 11f;

    /** Хроматическая аберрация: доля изгиба, на которую расходятся красный и синий каналы. */
    public static float aberration = 0.35f;
    /** Дополнительное размытие фона прямо в шейдере, dp; 0 — только размытие захвата. */
    public static float extraBlurDp = 0f;
    /** Насыщенность фона под стеклом. */
    public static float frost = 1.12f;

    /** Объём: тёмная полоса у кромки и вертикальный градиент. */
    public static float depth = 0.7f;

    /** Сила бликов. */
    public static float specular = 0.9f;
    /** Откуда свет, градусы (0 — справа, 90 — снизу, 225 — сверху-слева, как у Apple). */
    public static float lightAngleDeg = 225f;
    /** Скорость блика, едущего при скролле (фаза на пиксель прокрутки). */
    public static float highlightSpeed = 0.012f;
    /** Сила едущего блика. */
    public static float highlightStrength = 0.55f;

    /** Яркость светящейся границы. */
    public static float edgeGlow = 0.55f;
    /** Глубина свечения внутрь стекла, dp. */
    public static float edgeGlowWidthDp = 6f;
    /** Цвет свечения границы, RGB 0..1. */
    public static float glowR = 1f, glowG = 1f, glowB = 1f;

    /** Сила ряби при касании. */
    public static float ripple = 0.8f;
    /** До куда расходится волна, dp. */
    public static float rippleRadiusDp = 48f;
    /** Сколько живёт рябь, мс. */
    public static long rippleDurationMs = 650;

    /** Свет в радианах для шейдера. */
    public static float lightAngle() {
        return (float) Math.toRadians(lightAngleDeg);
    }

    /** Пиксели узла линзы из dp: узел может быть уменьшен в downsample раз. */
    public static float px(float dp, float scale) {
        return AndroidUtilities.dp(dp) * scale;
    }
}
