package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

public final class ChinaHatModule extends Module {
    public final NumberSetting radius = add(new NumberSetting("Radius", 0.62, 0.30, 1.20, 0.01));
    public final NumberSetting height = add(new NumberSetting("Height", 0.36, 0.15, 0.80, 0.01));
    public final NumberSetting opacity = add(new NumberSetting("Opacity", 0.55, 0.15, 1.00, 0.05));
    public final BoolSetting rim = add(new BoolSetting("Rim glow", true));
    public final BoolSetting clientColor = add(new BoolSetting("Client color", true));
    public final NumberSetting hue = add(new NumberSetting("Hue", 0.0, 0.0, 1.0, 0.01));

    public ChinaHatModule() {
        super("China Hat", "Translucent neon cone above your head (third person).", Category.VISUALS, true);
    }

    @Override
    public void onWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.getPerspective().isFirstPerson()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;

        float td = ctx.tickCounter().getTickDelta(true);
        float a = fade.update();
        ClientPlayerEntity p = mc.player;
        Vec3d cam = ctx.camera().getPos();
        Vec3d pos = p.getLerpedPos(td);

        float x = (float) (pos.x - cam.x), z = (float) (pos.z - cam.z);
        float y = (float) (pos.y - cam.y) + p.getEyeHeight(p.getPose()) + 0.18f;
        float phase = (mc.world.getTime() + td) * 0.07f;
        float op = opacity.f() * a;
        float r = radius.f();
        Matrix4f m = ms.peek().getPositionMatrix();

        if (!clientColor.get()) Theme.override(hue.f());
        BufferBuilder b = Render3D.begin();
        Render3D.cone(b, m, x, y, z, r, height.f(), 56, op, op * 0.55f, phase);
        if (rim.get()) {
            Render3D.ring(b, m, x, y, z, r - 0.03f, r + 0.01f, 56, op * 1.2f, op * 1.2f, phase);
            Render3D.ring(b, m, x, y, z, r + 0.01f, r + 0.16f, 56, op * 0.8f, 0f, phase);
        }
        Render3D.end(b);
        Theme.clearOverride();
    }
}
