package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

public final class HitParticlesModule extends Module {
    public final NumberSetting amount = add(new NumberSetting("Amount", 14, 4, 40, 1));
    public final NumberSetting size = add(new NumberSetting("Size", 0.18, 0.06, 0.45, 0.01));
    public final NumberSetting life = add(new NumberSetting("Lifetime (ticks)", 24, 10, 60, 1));
    public final NumberSetting speed = add(new NumberSetting("Speed", 1.0, 0.4, 2.0, 0.1));
    public final BoolSetting clientColor = add(new BoolSetting("Client color", true));
    public final NumberSetting hue = add(new NumberSetting("Hue", 0.0, 0.0, 1.0, 0.01));

    private static final class P {
        double x, y, z, px, py, pz, vx, vy, vz;
        int age, max;
        float size, t, spin, spinSpeed;
    }

    private final List<P> particles = new ArrayList<>();
    private final Random rnd = new Random();

    public HitParticlesModule() {
        super("Hit Particles", "Glowing sparks that fly out when you hit something.", Category.VISUALS, true);
    }

    @Override public void onDisable() { particles.clear(); }

    @Override
    public void onAttack(Entity e) {
        if (particles.size() > 600) return;
        double cx = e.getX(), cy = e.getBodyY(0.6), cz = e.getZ();
        for (int i = 0; i < amount.i(); i++) {
            P p = new P();
            p.x = p.px = cx + (rnd.nextDouble() - 0.5) * e.getWidth() * 0.6;
            p.y = p.py = cy + (rnd.nextDouble() - 0.5) * 0.3;
            p.z = p.pz = cz + (rnd.nextDouble() - 0.5) * e.getWidth() * 0.6;
            double th = rnd.nextDouble() * Math.PI * 2, ph = Math.acos(2 * rnd.nextDouble() - 1);
            double spd = (0.05 + rnd.nextDouble() * 0.16) * speed.get();
            p.vx = Math.sin(ph) * Math.cos(th) * spd;
            p.vy = Math.abs(Math.cos(ph)) * spd + 0.04;
            p.vz = Math.sin(ph) * Math.sin(th) * spd;
            p.max = Math.max(6, life.i() + rnd.nextInt(9) - 4);
            p.size = size.f() * (0.6f + rnd.nextFloat() * 0.8f);
            p.t = rnd.nextFloat();
            p.spin = rnd.nextFloat() * 6.28f;
            p.spinSpeed = (rnd.nextFloat() - 0.5f) * 0.4f;
            particles.add(p);
        }
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null) return;
        Iterator<P> it = particles.iterator();
        while (it.hasNext()) {
            P p = it.next();
            p.px = p.x; p.py = p.y; p.pz = p.z;
            if (++p.age >= p.max) { it.remove(); continue; }
            p.vy -= 0.018;
            p.vx *= 0.94; p.vy *= 0.96; p.vz *= 0.94;
            double nx = p.x + p.vx, ny = p.y + p.vy, nz = p.z + p.vz;
            BlockPos bp = BlockPos.ofFloored(nx, ny, nz);
            BlockState st = mc.world.getBlockState(bp);
            if (!st.getCollisionShape(mc.world, bp).isEmpty()) {
                // столкновение: отскок с потерей энергии
                p.vy = -p.vy * 0.45; p.vx *= 0.7; p.vz *= 0.7;
            } else {
                p.x = nx; p.y = ny; p.z = nz;
            }
            p.spin += p.spinSpeed;
        }
    }

    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (particles.isEmpty()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Camera camera = ctx.camera();
        Vec3d cp = camera.getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        Matrix4f m = ms.peek().getPositionMatrix();
        Quaternionf rot = camera.getRotation();

        if (!clientColor.get()) Theme.override(hue.f());
        BufferBuilder b = Render3D.begin();
        for (P p : particles) {
            float lifeLeft = 1f - (p.age + td) / p.max;
            if (lifeLeft <= 0f) continue;
            float x = (float) (Anim.lerp(p.px, p.x, td) - cp.x);
            float y = (float) (Anim.lerp(p.py, p.y, td) - cp.y);
            float z = (float) (Anim.lerp(p.pz, p.z, td) - cp.z);
            float alpha = (float) Math.pow(lifeLeft, 1.3);
            float sz = p.size * (0.4f + 0.6f * lifeLeft);
            Render3D.star(b, m, rot, x, y, z, sz, p.spin + td * p.spinSpeed, Theme.gradient(p.t), alpha);
        }
        Render3D.end(b);
        Theme.clearOverride();
    }
}
