package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.ItemPhysicsModule;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Экспериментально: выпавшие предметы лежат на земле и не крутятся. */
@Mixin(ItemEntityRenderer.class)
public abstract class ItemEntityRendererMixin {

    @ModifyArg(method = {"render", "renderStack"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;multiply(Lorg/joml/Quaternionf;)V", ordinal = 0),
        index = 0, require = 0)
    private Quaternionf bloodvisual$spin(Quaternionf original) {
        ItemPhysicsModule m = ModuleManager.INSTANCE.get(ItemPhysicsModule.class);
        if (!m.isEnabled()) return original;
        if (m.layFlat.get()) return new Quaternionf().rotationX((float) (Math.PI / 2));
        return m.stopBobbing.get() ? new Quaternionf() : original;
    }

    @ModifyArg(method = {"render", "renderStack"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(FFF)V", ordinal = 0),
        index = 1, require = 0)
    private float bloodvisual$bobF(float y) {
        ItemPhysicsModule m = ModuleManager.INSTANCE.get(ItemPhysicsModule.class);
        if (!m.isEnabled() || !m.stopBobbing.get()) return y;
        return m.layFlat.get() ? 0.04f : 0.2f;
    }

    @ModifyArg(method = {"render", "renderStack"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/util/math/MatrixStack;translate(DDD)V", ordinal = 0),
        index = 1, require = 0)
    private double bloodvisual$bobD(double y) {
        ItemPhysicsModule m = ModuleManager.INSTANCE.get(ItemPhysicsModule.class);
        if (!m.isEnabled() || !m.stopBobbing.get()) return y;
        return m.layFlat.get() ? 0.04 : 0.2;
    }
}
