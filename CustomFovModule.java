package dev.blood.visual.module.impl;

import dev.blood.visual.mixin.SimpleOptionAccessor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/**
 * Пишет значение FOV прямо в опцию (в обход ограничения слайдера), поэтому спринт/зум-эффекты
 * продолжают работать как в ваниле. Исходное значение возвращается при выключении.
 */
public final class CustomFovModule extends Module {
    public final NumberSetting fov = add(new NumberSetting("FOV", 100, 30, 160, 1));
    private int saved = 70;
    private boolean applied;

    public CustomFovModule() {
        super("Custom FOV", "Field of view beyond the vanilla limit.", Category.UTILITIES, false);
    }

    @SuppressWarnings("unchecked")
    private void raw(int v) {
        ((SimpleOptionAccessor<Integer>) (Object) MinecraftClient.getInstance().options.getFov()).bloodvisual$setRawValue(v);
    }

    @Override
    public void onEnable() {
        int cur = MinecraftClient.getInstance().options.getFov().getValue();
        saved = Math.min(cur, 110);
        raw(fov.i());
        applied = true;
    }

    @Override public void onDisable() { restore(); }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!applied) { saved = Math.min(mc.options.getFov().getValue(), 110); applied = true; }
        raw(fov.i());
    }

    public void restore() {
        if (applied) raw(saved);
        applied = false;
    }
}
