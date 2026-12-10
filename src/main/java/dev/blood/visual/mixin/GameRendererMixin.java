package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.CustomFovModule;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void bloodvisual$fov(Camera camera, float tickDelta, boolean changingFov, CallbackInfoReturnable<Double> cir) {
        if (!changingFov) return; // руку не трогаем
        CustomFovModule m = ModuleManager.INSTANCE.get(CustomFovModule.class);
        if (!m.isEnabled()) return;
        double base = Math.max(1.0, MinecraftClient.getInstance().options.getFov().getValue());
        double v = cir.getReturnValueD();
        cir.setReturnValue(m.keepEffects.get() ? m.fov.get() * (v / base) : m.fov.get());
    }
}
