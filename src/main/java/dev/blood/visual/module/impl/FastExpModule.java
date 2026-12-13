package dev.blood.visual.module.impl;

import dev.blood.visual.mixin.MinecraftClientAccessor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.NumberSetting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;

/** Убирает клиентскую задержку между бросками бутылочек опыта. */
public final class FastExpModule extends Module {
    public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 0, 0, 4, 1));

    public FastExpModule() {
        super("Fast EXP", "Throw experience bottles without the use delay.", Category.UTILITIES, false);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null) return;
        boolean xp = mc.player.getMainHandStack().isOf(Items.EXPERIENCE_BOTTLE)
            || mc.player.getOffHandStack().isOf(Items.EXPERIENCE_BOTTLE);
        if (xp) ((MinecraftClientAccessor) mc).bloodvisual$setItemUseCooldown(delay.i());
    }
}
