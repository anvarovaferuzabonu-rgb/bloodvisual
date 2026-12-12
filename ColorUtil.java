package dev.blood.visual.util;

public final class ColorUtil {
    private ColorUtil() {}

    private static float c01(float v) { return v < 0f ? 0f : Math.min(v, 1f); }

    /** Умножает альфу цвета на a (0..1). */
    public static int alpha(int c, float a) {
        int base = (c >>> 24) & 255;
        int na = Math.round(base * c01(a));
        return (na << 24) | (c & 0xFFFFFF);
    }

    public static int lerp(int a, int b, float t) {
        t = c01(t);
        int aa = (a >>> 24) & 255, ar = (a >> 16) & 255, ag = (a >> 8) & 255, ab = a & 255;
        int ba = (b >>> 24) & 255, br = (b >> 16) & 255, bg = (b >> 8) & 255, bb = b & 255;
        return (Math.round(aa + (ba - aa) * t) << 24)
             | (Math.round(ar + (br - ar) * t) << 16)
             | (Math.round(ag + (bg - ag) * t) << 8)
             |  Math.round(ab + (bb - ab) * t);
    }

    /** Затемняет/осветляет RGB, альфа сохраняется. */
    public static int shade(int c, float s) {
        int a = (c >>> 24) & 255;
        int r = Math.min(255, Math.round(((c >> 16) & 255) * s));
        int g = Math.min(255, Math.round(((c >> 8) & 255) * s));
        int b = Math.min(255, Math.round((c & 255) * s));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    /** HSB -> непрозрачный ARGB. h берётся по модулю 1. */
    public static int hsb(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        s = c01(s);
        v = c01(v);
        float c = v * s;
        float x = c * (1f - Math.abs((h * 6f) % 2f - 1f));
        float m = v - c;
        float r, g, b;
        switch ((int) (h * 6f) % 6) {
            case 0 -> { r = c; g = x; b = 0; }
            case 1 -> { r = x; g = c; b = 0; }
            case 2 -> { r = 0; g = c; b = x; }
            case 3 -> { r = 0; g = x; b = c; }
            case 4 -> { r = x; g = 0; b = c; }
            default -> { r = c; g = 0; b = x; }
        }
        return 0xFF000000
            | (Math.round((r + m) * 255f) << 16)
            | (Math.round((g + m) * 255f) << 8)
            |  Math.round((b + m) * 255f);
    }
}
