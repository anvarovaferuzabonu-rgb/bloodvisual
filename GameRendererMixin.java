package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.AspectRatioModule;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import net.minecraft.client.render.GameRenderer;

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {

    /** Меняем матрицу проекции в самом источнике — её используют и отрисовка, и отсечение чанков (нет «съезжающей» картинки). */
    @Inject(method = "getBasicProjectionMatrix(F)Lorg/joml/Matrix4f;", at = @At("RETURN"), require = 0)
    private void bloodvisual$aspect(float fov, CallbackInfoReturnable<Matrix4f> cir) {
        ModuleManager.INSTANCE.get(AspectRatioModule.class).applyFromMixin(cir.getReturnValue());
    }
}
