package dev.blood.visual.util;

/** Easing-функции и сглаживаемое значение (экспоненциальный lerp, не зависит от FPS). */
public final class Anim {
    private Anim() {}

    public static float clamp01(float v) { return v < 0f ? 0f : Math.min(v, 1f); }
    public static float lerp(float a, float b, float t) { return a + (b - a) * t; }
    public static double lerp(double a, double b, double t) { return a + (b - a) * t; }

    public static float easeOutCubic(float t) {
        float u = 1f - clamp01(t);
        return 1f - u * u * u;
    }

    public static float easeInOutCubic(float t) {
        t = clamp01(t);
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3) / 2f;
    }

    public static float easeOutBack(float t) {
        t = clamp01(t);
        float c1 = 1.70158f, c3 = c1 + 1f, u = t - 1f;
        return 1f + c3 * u * u * u + c1 * u * u;
    }

    /** Значение, плавно догоняющее target. Каждый экземпляр считает свой dt. */
    public static final class Smooth {
        public float value, target, speed;
        private long last = System.nanoTime();

        public Smooth(float start, float speed) {
            this.value = start;
            this.target = start;
            this.speed = speed;
        }

        public float update() {
            long now = System.nanoTime();
            float dt = Math.min(0.1f, (now - last) / 1_000_000_000f);
            last = now;
            value += (target - value) * (1f - (float) Math.exp(-speed * dt));
            if (Math.abs(target - value) < 0.0005f) value = target;
            return value;
        }
    }
}
