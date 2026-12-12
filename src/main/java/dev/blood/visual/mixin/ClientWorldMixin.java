package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.AmbienceModule;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Цвет неба и облаков (Ambience). getSkyColor(Vec3d, float) и getCloudsColor(float) возвращают int. */
@Mixin(ClientWorld.class)
public abstract class ClientWorldMixin {

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void bloodvisual$sky(CallbackInfoReturnable<Integer> cir) {
        HookStatus.sky = true;
        AmbienceModule a = ModuleManager.INSTANCE.get(AmbienceModule.class);
        if (!a.isEnabled()) return;
        int c = a.skyColor();
        if (c == 0) return;
        cir.setReturnValue(AmbienceModule.mix(cir.getReturnValue(), c, a.skyStrength()));
    }

    @Inject(method = "getCloudsColor", at = @At("RETURN"), cancellable = true, require = 0)
    private void bloodvisual$clouds(CallbackInfoReturnable<Integer> cir) {
        HookStatus.clouds = true;
        AmbienceModule a = ModuleManager.INSTANCE.get(AmbienceModule.class);
        if (!a.isEnabled() || !a.cloudTint.get()) return;
        int c = a.skyColor();
        if (c == 0) return;
        cir.setReturnValue(AmbienceModule.mix(cir.getReturnValue(), c, a.skyStrength() * 0.8f));
    }
}
