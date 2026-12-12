package dev.blood.visual.module.impl;

import dev.blood.visual.emote.EmoteManager;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;

/** Меню эмоций на клавишу B (см. EmoteScreen). Видишь только ты. */
public final class AnimationsModule extends Module {
    public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.5, 2.0, 0.1));
    public final BoolSetting autoThird = add(new BoolSetting("Auto third person", true));
    public final BoolSetting stopOnMove = add(new BoolSetting("Stop on move", true));

    public AnimationsModule() {
        super("Animations", "Emotes on the B key: dances, wave, sit. Only you can see them.", Category.VISUALS, true);
    }

    @Override public void onDisable() { EmoteManager.stop(); }

    @Override
    public void onTick(MinecraftClient mc) {
        EmoteManager.speed = speed.f();
        if (!EmoteManager.isActive() || mc.currentScreen != null) return;
        boolean moving = mc.options.forwardKey.isPressed() || mc.options.backKey.isPressed()
            || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed()
            || mc.options.jumpKey.isPressed() || mc.options.sneakKey.isPressed();
        if (stopOnMove.get() && moving) EmoteManager.stop();
    }
}
