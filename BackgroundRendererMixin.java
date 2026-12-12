package dev.blood.visual.mixin;

import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.AmbienceModule;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.render.BackgroundRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Цвет тумана у горизонта следует цвету неба, чтобы не было «шва». */
@Mixin(BackgroundRenderer.class)
public abstract class BackgroundRendererMixin {

    @Inject(method = "getFogColor", at = @At("RETURN"), require = 0)
    private static void bloodvisual$fog(CallbackInfoReturnable<Vector4f> cir) {
        HookStatus.fog = true;
        AmbienceModule a = ModuleManager.INSTANCE.get(AmbienceModule.class);
        if (!a.isEnabled() || !a.fogFollows.get()) return;
        int c = a.skyColor();
        if (c == 0) return;
        Vector4f v = cir.getReturnValue();
        float s = a.skyStrength();
        float r = ((c >> 16) & 255) / 255f, g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        v.set(v.x + (r - v.x) * s, v.y + (g - v.y) * s, v.z + (b - v.z) * s, v.w);
    }
}
