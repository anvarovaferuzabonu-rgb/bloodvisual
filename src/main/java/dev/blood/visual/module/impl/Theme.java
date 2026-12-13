package dev.blood.visual.render;

import dev.blood.visual.util.ColorUtil;

/** Глобальная тема. По умолчанию кроваво-красный градиент. */
public final class Theme {
    private Theme() {}

    public static float hue = 0.985f;   // основной оттенок
    public static float sat = 0.80f;
    public static float bri = 1.00f;
    public static float shift = 0.02f;  // смещение оттенка второго цвета
    public static final float DIM = 0.72f; // второй цвет темнее первого

    public static final int TEXT = 0xFFF0F0F5;
    public static final int SUB  = 0xFF8E8EA0;

    // локальная подмена цвета для модулей с выключенным "Client color"
    private static boolean ov;
    private static int ovA, ovB;

    public static int accent()  { return ov ? ovA : ColorUtil.hsb(hue, sat, bri); }
    public static int accent2() { return ov ? ovB : accent2Of(hue, sat, shift, bri); }

    public static int accent2Of(float h, float s, float shift, float b) {
        return ColorUtil.hsb(h + shift, s < 0.05f ? 0f : Math.max(0.35f, s), b * DIM);
    }

    public static int gradient(float t) { return ColorUtil.lerp(accent(), accent2(), t); }

    public static void override(float h) {
        ov = true;
        ovA = ColorUtil.hsb(h, 0.85f, 1f);
        ovB = accent2Of(h, 0.85f, 0.05f, 1f);
    }

    public static void clearOverride() { ov = false; }
}
