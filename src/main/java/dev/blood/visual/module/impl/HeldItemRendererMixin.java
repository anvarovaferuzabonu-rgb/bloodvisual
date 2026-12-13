package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.CustomHandModule;
import dev.blood.visual.module.impl.SwingAnimationModule;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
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

    /** Своя рука: точка входа отрисовки обеих рук от первого лица (работает и с пустой рукой). */
    @Inject(method = "renderItem(FLnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider$Immediate;Lnet/minecraft/client/network/ClientPlayerEntity;I)V",
        at = @At("HEAD"), require = 0)
    private void bloodvisual$hand(float tickDelta, MatrixStack matrices, VertexConsumerProvider.Immediate vcp,
                                  ClientPlayerEntity player, int light, CallbackInfo ci) {
        HookStatus.hand = true;
        CustomHandModule h = ModuleManager.INSTANCE.get(CustomHandModule.class);
        if (!h.isEnabled()) return;
        matrices.translate(h.ox.f(), h.oy.f(), h.oz.f());
        float s = h.scale.f();
        matrices.scale(s, s, s);
        matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(h.rx.f()));
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(h.ry.f()));
        matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(h.rz.f()));
    }

    /** Заменяет ванильное смещение руки при взмахе выбранной анимацией. */
    @Inject(method = "applySwingOffset", at = @At("HEAD"), cancellable = true, require = 0)
    private void bloodvisual$swing(MatrixStack matrices, Arm arm, float swingProgress, CallbackInfo ci) {
        HookStatus.swing = true;
        SwingAnimationModule mod = ModuleManager.INSTANCE.get(SwingAnimationModule.class);
        if (!mod.isEnabled()) return;

        float k = mod.strength.f();
        int side = arm == Arm.RIGHT ? 1 : -1;
        float arc = MathHelper.sin(swingProgress * (float) Math.PI);
        float sweep = Anim.easeInOutCubic(swingProgress);

        switch (mod.mode.index()) {
            case 1 -> {
                matrices.translate(side * (0.45f - 0.9f * sweep) * arc * k, -0.10f * arc * k, -0.35f * arc * k);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (65f - 130f * sweep) * arc * k));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * -75f * arc * k));
            }
            case 2 -> {
                matrices.translate(0f, -0.10f * arc * k, -0.45f * arc * k);
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 360f * sweep));
            }
            case 3 -> {
                matrices.translate(0f, 0.20f * arc * k, -0.55f * arc * k);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees((-85f + 170f * sweep) * arc * k));
            }
            case 4 -> {
                float thrust = arc * arc;
                matrices.translate(side * 0.10f * arc * k, 0.12f * arc * k, -0.95f * thrust * k);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-60f * arc * k));
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * 15f * arc * k));
            }
            case 5 -> {
                matrices.translate(0f, 0.15f * arc * k, -0.50f * arc * k);
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-360f * sweep));
            }
            default -> {
                matrices.translate(side * (0.5f - sweep) * 0.56f * arc * k, -0.18f * arc * k, -0.50f * arc * k);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(side * (-25f + 70f * sweep) * arc * k));
                matrices.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * (30f - 75f * sweep) * arc * k));
                matrices.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35f * arc * k));
            }
        }
        ci.cancel();
    }
}
