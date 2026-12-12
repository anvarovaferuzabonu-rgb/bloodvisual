package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.NumberSetting;

/** Логика в HeldItemRendererMixin. */
public final class CustomHandModule extends Module {
    public final NumberSetting ox = add(new NumberSetting("Offset X", 0.0, -1.0, 1.0, 0.01));
    public final NumberSetting oy = add(new NumberSetting("Offset Y", 0.0, -1.0, 1.0, 0.01));
    public final NumberSetting oz = add(new NumberSetting("Offset Z", 0.0, -1.0, 1.0, 0.01));
    public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.3, 1.6, 0.01));
    public final NumberSetting rx = add(new NumberSetting("Rotate X", 0.0, -180, 180, 1));
    public final NumberSetting ry = add(new NumberSetting("Rotate Y", 0.0, -180, 180, 1));
    public final NumberSetting rz = add(new NumberSetting("Rotate Z", 0.0, -180, 180, 1));

    public CustomHandModule() {
        super("Custom Hand", "Position, size and rotation of the first-person hand/item.", Category.VISUALS, false);
    }
}
