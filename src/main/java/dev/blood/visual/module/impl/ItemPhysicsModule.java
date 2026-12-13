package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;

/** Экспериментально. Логика в ItemEntityRendererMixin. */
public final class ItemPhysicsModule extends Module {
    public final BoolSetting layFlat = add(new BoolSetting("Lay flat", true));
    public final BoolSetting stopBobbing = add(new BoolSetting("Stop bobbing", true));

    public ItemPhysicsModule() {
        super("Item Physics", "Dropped items lie on the ground instead of spinning (experimental).", Category.VISUALS, false);
    }
}
