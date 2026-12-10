package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Атмосфера: клиентское время суток (небо), погода, цветовой тон экрана + свои частицы
 * (листопад, снег, угольки, светлячки). Сервер ничего не знает — всё только у тебя на экране.
 */
public final class AmbienceModule extends Module {
    private enum Kind { NONE, LEAVES, SNOW, EMBERS, FIREFLY }

    private static final String[] NAMES = {"Golden Autumn", "Winter", "Starry Night", "Sunset", "Blood Moon", "Clear Day"};
    private static final long[]  TIME   = {11500, 1500, 18000, 12800, 18000, 6000};
    private static final int[]   TINT   = {0xFFFF8A2B, 0xFF7FB2FF, 0xFF2A3F9E, 0xFFFF6A2A, 0xFFB0101F, 0x00000000};
    private static final float[] TINT_A = {0.10f, 0.09f, 0.10f, 0.09f, 0.15f, 0f};
    private static final Kind[]  KIND   = {Kind.LEAVES, Kind.SNOW, Kind.FIREFLY, Kind.NONE, Kind.EMBERS, Kind.NONE};
    private static final int[] LEAF_COLORS = {0xFFE8761A, 0xFFC0392B, 0xFFE0A91C, 0xFF8B4A1F};

    public final ModeSetting preset = add(new ModeSetting("Preset", NAMES));
    public final BoolSetting lockTime = add(new BoolSetting("Lock time", true));
    public final BoolSetting clearWeather = add(new BoolSetting("Clear weather", true));
    public final NumberSetting density = add(new NumberSetting("Particles", 1.0, 0.0, 2.0, 0.1));
    public final NumberSetting tint = add(new NumberSetting("Color tint", 1.0, 0.0, 2.0, 0.1));

    private static final class F {
        double x, y, z, px, py, pz, vx, vy, vz;
        int age, max, color;
        float size, rot, rotSpeed, phase;
    }

    private final List<F> flakes = new ArrayList<>();
    private final Random rnd = new Random();
    private int lastPreset = -1;

    public AmbienceModule() {
        super("Ambience", "Sky, weather and mood: autumn, winter, night, blood moon.", Category.VISUALS, false);
    }

    @Override public void onDisable() { flakes.clear(); }

    @Override
    public void onFrameStart(MinecraftClient mc) {
        ClientWorld w = mc.world;
        if (w == null) return;
        if (lockTime.get()) w.getLevelProperties().setTimeOfDay(TIME[preset.index()]);
        if (clearWeather.get()) { w.setRainGradient(0f); w.setThunderGradient(0f); }
    }

    // ---------------------------------------------------------------- тик частиц
    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.world == null || mc.player == null) return;
        int pi = preset.index();
        if (pi != lastPreset) { flakes.clear(); lastPreset = pi; }
        Kind kind = KIND[pi];

        if (kind != Kind.NONE && density.get() > 0.01) {
            double rate = switch (kind) { case SNOW -> 6.0; case LEAVES -> 2.2; case EMBERS -> 3.5; case FIREFLY -> 0.6; default -> 0.0; };
            double n = rate * density.get();
            int count = (int) n + (rnd.nextDouble() < n - (int) n ? 1 : 0);
            for (int i = 0; i < count && flakes.size() < 500; i++) spawn(mc, kind);
        }

        Iterator<F> it = flakes.iterator();
        while (it.hasNext()) {
            F f = it.next();
            f.px = f.x; f.py = f.y; f.pz = f.z;
            if (++f.age >= f.max) { it.remove(); continue; }
            switch (kind) {
                case SNOW, LEAVES -> {
                    float sway = kind == Kind.LEAVES ? 0.005f : 0.0025f;
                    f.vx += Math.sin(f.age * 0.09 + f.phase) * sway;
                    f.vz += Math.cos(f.age * 0.07 + f.phase) * sway;
                    f.vx *= 0.96; f.vz *= 0.96;
                }
                case EMBERS -> { f.vx += (rnd.nextDouble() - 0.5) * 0.01; f.vz += (rnd.nextDouble() - 0.5) * 0.01; }
                case FIREFLY -> {
                    f.vx = clampV(f.vx + (rnd.nextDouble() - 0.5) * 0.006);
                    f.vy = clampV(f.vy + (rnd.nextDouble() - 0.5) * 0.006);
                    f.vz = clampV(f.vz + (rnd.nextDouble() - 0.5) * 0.006);
                }
                default -> {}
            }
            double nx = f.x + f.vx, ny = f.y + f.vy, nz = f.z + f.vz;
            BlockPos bp = BlockPos.ofFloored(nx, ny, nz);
            BlockState st = mc.world.getBlockState(bp);
            if (!st.getCollisionShape(mc.world, bp).isEmpty()) {
                if (kind == Kind.SNOW || kind == Kind.LEAVES) { it.remove(); continue; }
                f.vx = -f.vx; f.vy = -f.vy; f.vz = -f.vz;
            } else {
                f.x = nx; f.y = ny; f.z = nz;
            }
            f.rot += f.rotSpeed;
        }
    }

    private static double clampV(double v) { return Math.max(-0.03, Math.min(0.03, v)); }

    private void spawn(MinecraftClient mc, Kind kind) {
        double px = mc.player.getX(), py = mc.player.getY(), pz = mc.player.getZ();
        double ang = rnd.nextDouble() * Math.PI * 2;
        double dist = Math.sqrt(rnd.nextDouble()) * (kind == Kind.FIREFLY ? 10.0 : 15.0);
        F f = new F();
        f.x = f.px = px + Math.cos(ang) * dist;
        f.z = f.pz = pz + Math.sin(ang) * dist;
        f.phase = rnd.nextFloat() * 6.28f;
        f.rot = rnd.nextFloat() * 6.28f;
        f.rotSpeed = (rnd.nextFloat() - 0.5f) * 0.18f;
        switch (kind) {
            case SNOW -> {
                f.y = f.py = py + 5 + rnd.nextDouble() * 9;
                f.vy = -(0.045 + rnd.nextDouble() * 0.035);
                f.size = 0.045f + rnd.nextFloat() * 0.05f; f.max = 260; f.color = 0xFFFFFFFF;
            }
            case LEAVES -> {
                f.y = f.py = py + 5 + rnd.nextDouble() * 9;
                f.vy = -(0.018 + rnd.nextDouble() * 0.02);
                f.size = 0.11f + rnd.nextFloat() * 0.08f; f.max = 320;
                f.color = LEAF_COLORS[rnd.nextInt(LEAF_COLORS.length)];
            }
            case EMBERS -> {
                f.y = f.py = py - 1 + rnd.nextDouble() * 4;
                f.vy = 0.025 + rnd.nextDouble() * 0.03;
                f.size = 0.04f + rnd.nextFloat() * 0.05f; f.max = 70 + rnd.nextInt(60);
                f.color = rnd.nextBoolean() ? 0xFFFF4A1F : 0xFFFF9A2E;
            }
            case FIREFLY -> {
                f.y = f.py = py + 0.5 + rnd.nextDouble() * 3.5;
                f.size = 0.05f + rnd.nextFloat() * 0.03f; f.max = 200 + rnd.nextInt(200); f.color = 0xFFC8FF55;
            }
            default -> { return; }
        }
        flakes.add(f);
    }

    // ---------------------------------------------------------------- тон экрана
    @Override
    public void onHud(DrawContext ctx) {
        int pi = preset.index();
        float ta = TINT_A[pi] * tint.f() * fade.update();
        if (ta <= 0.003f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        int c = TINT[pi];
        int flat = ColorUtil.alpha(c, Math.min(1f, ta * 0.55f));
        int edge = ColorUtil.alpha(c, Math.min(1f, ta * 1.8f));
        int none = ColorUtil.alpha(c, 0f);
        float e = Math.min(w, h) * 0.35f;
        Render2D.quad4(ctx, 0, 0, w, h, flat, flat, flat, flat);
        Render2D.quad4(ctx, 0, 0, w, e, edge, edge, none, none);
        Render2D.quad4(ctx, 0, h - e, w, e, none, none, edge, edge);
        Render2D.quad4(ctx, 0, 0, e, h, edge, none, none, edge);
        Render2D.quad4(ctx, w - e, 0, e, h, none, edge, edge, none);
    }

    // ---------------------------------------------------------------- частицы в мире
    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (flakes.isEmpty()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Camera camera = ctx.camera();
        Vec3d cp = camera.getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        Matrix4f m = ms.peek().getPositionMatrix();
        Quaternionf rot = camera.getRotation();
        Kind kind = KIND[preset.index()];

        BufferBuilder b = Render3D.begin();
        for (F f : flakes) {
            float fin = Math.min(1f, f.age / 12f), fout = Math.min(1f, (f.max - f.age) / 20f);
            float alpha = fin * fout;
            if (kind == Kind.FIREFLY) alpha *= 0.55f + 0.45f * (float) Math.sin(f.age * 0.15 + f.phase);
            if (alpha <= 0.01f) continue;
            float x = (float) (Anim.lerp(f.px, f.x, td) - cp.x);
            float y = (float) (Anim.lerp(f.py, f.y, td) - cp.y);
            float z = (float) (Anim.lerp(f.pz, f.z, td) - cp.z);
            float r = f.rot + td * f.rotSpeed;
            if (kind == Kind.LEAVES) Render3D.leaf(b, m, rot, x, y, z, f.size, r, f.color, alpha);
            else Render3D.star(b, m, rot, x, y, z, f.size, r, f.color, alpha);
        }
        Render3D.end(b);
    }
}
