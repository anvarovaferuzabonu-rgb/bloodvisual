package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.NumberSetting;

/** Логика живёт в HeldItemRendererMixin; здесь только настройки. */
public final class SwingAnimationModule extends Module {
    public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.3, 2.0, 0.05));

    public SwingAnimationModule() {
        super("Swing Animation", "Smooth custom arc for the first-person swing.", Category.VISUALS, true);
    }
}
