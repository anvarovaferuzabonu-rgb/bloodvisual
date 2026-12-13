package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.util.HookStatus;
import net.minecraft.client.MinecraftClient;
import org.joml.Matrix4f;

/**
 * Растягивает картинку по горизонтали. Работает через событие Fabric WorldRenderEvents.START:
 * там доступна матрица проекции, которую игра использует для кадра, и мы меняем в ней соотношение сторон.
 */
public final class AspectRatioModule extends Module {
    private static final float[] VALUES = {0f, 4f / 3f, 5f / 4f, 16f / 10f, 21f / 9f, 1f, 3f / 2f};
    public final ModeSetting preset = add(new ModeSetting("Preset", "Custom", "4:3", "5:4", "16:10", "21:9", "1:1", "3:2"));
    public final NumberSetting ratio = add(new NumberSetting("Ratio", 1.33, 0.5, 3.0, 0.01));

    public AspectRatioModule() {
        super("Aspect Ratio", "Stretches the picture: 4:3, 21:9 or custom.", Category.UTILITIES, false);
    }

    public float target() {
        int i = preset.index();
        return i == 0 ? ratio.f() : VALUES[i];
    }

    private void scale(Matrix4f projection) {
        if (!isEnabled() || projection == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float cur = (float) mc.getWindow().getFramebufferWidth() / (float) Math.max(1, mc.getWindow().getFramebufferHeight());
        projection.m00(projection.m00() * cur / target());
    }

    /** Основной путь: миксин на GameRenderer.getBasicProjectionMatrix. */
    public void applyFromMixin(Matrix4f projection) {
        HookStatus.aspectMixin = true;
        HookStatus.aspect = true;
        scale(projection);
    }

    /** Запасной путь (событие Fabric): работает, только если миксин ни разу не сработал. */
    public void apply(Matrix4f projection) {
        if (HookStatus.aspectMixin) return;
        HookStatus.aspect = true;
        scale(projection);
    }
}
