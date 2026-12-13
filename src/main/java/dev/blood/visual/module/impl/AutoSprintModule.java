package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import net.minecraft.client.MinecraftClient;

public final class AutoSprintModule extends Module {
    private boolean held;

    public AutoSprintModule() {
        super("Auto Sprint", "Sprints automatically while you walk forward.", Category.UTILITIES, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.currentScreen != null) return;
        if (mc.options.forwardKey.isPressed() && !mc.options.sneakKey.isPressed()) {
            mc.options.sprintKey.setPressed(true);
            held = true;
        } else if (held) {
            mc.options.sprintKey.setPressed(false);
            held = false;
        }
    }

    @Override
    public void onDisable() {
        if (held) MinecraftClient.getInstance().options.sprintKey.setPressed(false);
        held = false;
    }
}
