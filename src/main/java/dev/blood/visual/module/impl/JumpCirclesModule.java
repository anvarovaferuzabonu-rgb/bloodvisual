package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class JumpCirclesModule extends Module {
    public final NumberSetting radius = add(new NumberSetting("Radius", 1.8, 0.8, 4.0, 0.1));
    public final NumberSetting duration = add(new NumberSetting("Duration (ticks)", 22, 10, 50, 1));
    public final NumberSetting thickness = add(new NumberSetting("Ring thickness", 0.07, 0.02, 0.30, 0.01));
    public final NumberSetting inner = add(new NumberSetting("Inner radius", 0.55, 0.0, 1.5, 0.05));
    public final NumberSetting height = add(new NumberSetting("Height", 0.02, 0.0, 0.50, 0.01));
    public final BoolSetting clientColor = add(new BoolSetting("Client color", true));
    public final NumberSetting hue = add(new NumberSetting("Hue", 0.0, 0.0, 1.0, 0.01));

    private static final class Circle {
        final double x, y, z;
        final int max;
        final float radius;
        int age;
        Circle(double x, double y, double z, int max, float radius) {
            this.x = x; this.y = y; this.z = z; this.max = max; this.radius = radius;
        }
    }

    private final List<Circle> circles = new ArrayList<>();
    private boolean wasOnGround = true;

    public JumpCirclesModule() {
        super("Jump Circles", "Neon rings expanding under your feet on every jump.", Category.VISUALS, true);
    }

    @Override public void onDisable() { circles.clear(); }

    @Override
    public void onTick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        boolean ground = p.isOnGround();
        if (wasOnGround && !ground && p.getVelocity().y > 0.1) {
            circles.add(new Circle(p.getX(), p.getY() + height.get(), p.getZ(), duration.i(), radius.f()));
        }
        wasOnGround = ground;
        Iterator<Circle> it = circles.iterator();
        while (it.hasNext()) if (++it.next().age >= duration.i() + 2) it.remove();
    }

    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (circles.isEmpty()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Vec3d cp = ctx.camera().getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        Matrix4f m = ms.peek().getPositionMatrix();
        float th = thickness.f(), in = inner.f();

        if (!clientColor.get()) Theme.override(hue.f());
        BufferBuilder b = Render3D.begin();
        for (Circle c : circles) {
            float t = Anim.clamp01((c.age + td) / c.max);
            float r = c.radius * (0.15f + 0.85f * Anim.easeOutCubic(t));
            float alpha = (float) Math.pow(1f - t, 1.4);
            float phase = (c.age + td) * 0.16f;
            float x = (float) (c.x - cp.x), y = (float) (c.y - cp.y), z = (float) (c.z - cp.z);
            Render3D.ring(b, m, x, y, z, r - th - in, r - th, 64, 0f, 0.35f * alpha, phase);          // внутренний шлейф
            Render3D.ring(b, m, x, y, z, r - th, r, 64, 0.95f * alpha, 0.95f * alpha, phase);       // яркая линия
            Render3D.ring(b, m, x, y, z, r, r + 0.28f, 64, 0.50f * alpha, 0f, phase);               // внешнее свечение
        }
        Render3D.end(b);
        Theme.clearOverride();
    }
}
