package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;

/** Логика в HeldItemRendererMixin; здесь режим и сила. */
public final class SwingAnimationModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Mode",
        "Smooth Arc", "Side Slash", "Spin 360", "Overhead Chop", "Stab", "Flip"));
    public final NumberSetting strength = add(new NumberSetting("Strength", 1.0, 0.3, 2.0, 0.05));

    public SwingAnimationModule() {
        super("Swing Animation", "Different swing animations: side slash, 360 spin, chop, stab, flip.", Category.VISUALS, true);
    }
}
