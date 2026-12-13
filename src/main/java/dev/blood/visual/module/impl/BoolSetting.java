package dev.blood.visual.module.setting;

import dev.blood.visual.util.Anim;

public final class BoolSetting extends Setting<Boolean> {
    public final Anim.Smooth anim = new Anim.Smooth(0f, 14f);

    public BoolSetting(String name, boolean def) {
        super(name, def);
        anim.value = anim.target = def ? 1f : 0f;
    }

    public void toggle() {
        value = !value;
        anim.target = value ? 1f : 0f;
    }
}
