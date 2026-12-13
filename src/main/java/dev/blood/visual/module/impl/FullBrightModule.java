package dev.blood.visual.module.impl;

import dev.blood.visual.mixin.SimpleOptionAccessor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** Поднимает gamma выше ванильного максимума. Исходное значение возвращается при выключении. */
public final class FullBrightModule extends Module {
    public final NumberSetting brightness = add(new NumberSetting("Brightness", 10, 2, 16, 1));
    private double saved = 1.0;
    private boolean applied;

    public FullBrightModule() {
        super("Full Bright", "Maximum light everywhere, no dark caves.", Category.UTILITIES, false);
    }

    @SuppressWarnings("unchecked")
    private void raw(double v) {
        ((SimpleOptionAccessor<Double>) (Object) MinecraftClient.getInstance().options.getGamma()).bloodvisual$setRawValue(v);
    }

    @Override
    public void onEnable() {
        double cur = MinecraftClient.getInstance().options.getGamma().getValue();
        saved = cur > 1.0 ? 1.0 : cur;
        raw(brightness.get());
        applied = true;
    }

    @Override public void onDisable() { restore(); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!applied) { saved = Math.min(1.0, mc.options.getGamma().getValue()); applied = true; }
        raw(brightness.get());
    }

    public void restore() {
        if (applied) raw(saved);
        applied = false;
    }
}
