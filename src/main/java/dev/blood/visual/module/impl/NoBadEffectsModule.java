package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffects;

/**
 * Убирает у клиентского игрока «картиночные» негативные эффекты (локально, сервер о них не знает).
 * Эффекты, влияющие на физику (замедление, усталость и т.п.), намеренно не трогаются.
 */
public final class NoBadEffectsModule extends Module {
    public final BoolSetting blindness = add(new BoolSetting("Blindness", true));
    public final BoolSetting darkness = add(new BoolSetting("Darkness", true));
    public final BoolSetting nausea = add(new BoolSetting("Nausea", true));

    public NoBadEffectsModule() {
        super("No Bad Effects", "Hides blindness, darkness and nausea visuals.", Category.UTILITIES, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        if (blindness.get()) p.removeStatusEffect(StatusEffects.BLINDNESS);
        if (darkness.get()) p.removeStatusEffect(StatusEffects.DARKNESS);
        if (nausea.get()) p.removeStatusEffect(StatusEffects.NAUSEA);
    }
}
