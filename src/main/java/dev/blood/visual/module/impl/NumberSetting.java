package dev.blood.visual.module.setting;

import java.util.Locale;

public final class NumberSetting extends Setting<Double> {
    public final double min, max, step;

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name, def);
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public float f() { return value.floatValue(); }
    public int i() { return (int) Math.round(value); }
    public double fraction() { return (value - min) / (max - min); }

    public void setFraction(double t) {
        t = Math.max(0.0, Math.min(1.0, t));
        double v = min + t * (max - min);
        if (step > 0) v = Math.round(v / step) * step;
        value = Math.max(min, Math.min(max, v));
    }

    public String display() {
        return step >= 1.0 ? String.valueOf((int) Math.round(value)) : String.format(Locale.ROOT, "%.2f", value);
    }
}
