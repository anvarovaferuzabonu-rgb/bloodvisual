package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;

/** Растягивает картинку по горизонтали. Логика в GameRendererMixin. */
public final class AspectRatioModule extends Module {
    private static final float[] VALUES = {0f, 4f / 3f, 5f / 4f, 16f / 10f, 21f / 9f, 1f, 3f / 2f};
    public final ModeSetting preset = add(new ModeSetting("Preset", "Custom", "4:3", "5:4", "16:10", "21:9", "1:1", "3:2"));
    public final NumberSetting ratio = add(new NumberSetting("Ratio", 1.33, 0.5, 3.0, 0.01));

    public AspectRatioModule() {
        super("Aspect Ratio", "Stretches the picture: 4:3, 21:9 or custom.", Category.UTILITIES, false);
    }

    public float target() {
        int i = preset.index();
        return i == 0 ? ratio.f() : VALUES[i];
    }
}
