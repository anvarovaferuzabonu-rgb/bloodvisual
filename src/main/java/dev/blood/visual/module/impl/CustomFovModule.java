package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;

/** Логика в GameRendererMixin; здесь только настройки. */
public final class CustomFovModule extends Module {
    public final NumberSetting fov = add(new NumberSetting("FOV", 100, 30, 160, 1));
    public final BoolSetting keepEffects = add(new BoolSetting("Keep sprint/zoom FOV", true));

    public CustomFovModule() {
        super("Custom FOV", "Field of view beyond the vanilla 110 limit.", Category.UTILITIES, false);
    }
}
