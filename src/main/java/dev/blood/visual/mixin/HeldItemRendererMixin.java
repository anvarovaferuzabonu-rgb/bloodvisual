package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.SwingAnimationModule;
import dev.blood.visual.util.Anim;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Arm;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HeldItemRenderer.class)
public abstract class HeldItemRendererMixin {

    /** Заменяет ванильное смещение руки при взмахе плавной дугой. */
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true)
    private void pulse$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        SwingAnimationModule mod = ModuleManager.INSTANCE.get(SwingAnimationModule.class);
        if (!mod.isEnabled()) return;

        float k = mod.strength.f();
        int side = arm == Arm.RIGHT ? 1 : -1;
        float arc = MathHelper.sin(swingProgress * (float) Math.PI);   // 0 -> 1 -> 0
        float sweep = Anim.easeInOutCubic(swingProgress);              // 0 -> 1, плавно

        matrices.translate(side * (0.5f - sweep) * 0.56f * arc * k, -0.18f * arc * k, -0.50f * arc * k);
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (-25f + 70f * sweep) * arc * k));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (30f - 75f * sweep) * arc * k));
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35f * arc * k));
        ci.cancel();
    }
}
