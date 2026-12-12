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
 * Атмосфера: время суток, погода, цвет неба/облаков/тумана (пресетный или свой), цветовой тон экрана,
 * частицы (листопад, снег, лепестки, угольки, светлячки) и северное сияние. Всё только у тебя на экране.
 */
public final class AmbienceModule extends Module {
    private enum Kind { NONE, LEAVES, SNOW, EMBERS, FIREFLY, PETALS }

    private static final String[] NAMES = {"Golden Autumn", "Winter", "Starry Night", "Sunset", "Blood Moon", "Clear Day", "Northern Lights", "Cherry Blossom"};
    private static final long[]  TIME   = {11500, 1500, 18000, 12800, 18000, 6000, 18000, 5000};
    private static final int[]   TINT   = {0xFFFF8A2B, 0xFF7FB2FF, 0xFF2A3F9E, 0xFFFF6A2A, 0xFFB0101F, 0x00000000, 0xFF1E3AAE, 0xFFFF9EC4};
    private static final float[] TINT_A = {0.10f, 0.09f, 0.10f, 0.09f, 0.15f, 0f, 0.08f, 0.10f};
    private static final int[]   SKY    = {0xFFF2B35A, 0xFFC8E0FF, 0xFF070B22, 0xFFFF8A55, 0xFF3A0508, 0, 0xFF040A1E, 0xFFFFC4DA};
    private static final Kind[]  KIND   = {Kind.LEAVES, Kind.SNOW, Kind.FIREFLY, Kind.NONE, Kind.EMBERS, Kind.NONE, Kind.FIREFLY, Kind.PETALS};
    private static final int[] LEAF_COLORS  = {0xFFE8761A, 0xFFC0392B, 0xFFE0A91C, 0xFF8B4A1F};
    private static final int[] PETAL_COLORS = {0xFFFFB7D5, 0xFFFF8FB8, 0xFFFFD6E6};
    private static final int AURORA = 6;

    public final ModeSetting preset = add(new ModeSetting("Preset", NAMES));
    public final BoolSetting lockTime = add(new BoolSetting("Lock time", true));
    public final BoolSetting clearWeather = add(new BoolSetting("Clear weather", true));
    public final NumberSetting density = add(new NumberSetting("Particles", 1.0, 0.0, 2.0, 0.1));
    public final NumberSetting tint = add(new NumberSetting("Color tint", 1.0, 0.0, 2.0, 0.1));
    // небо
    public final BoolSetting presetSky = add(new BoolSetting("Preset sky", true));
    public final BoolSetting customSky = add(new BoolSetting("Custom sky", false));
    public final NumberSetting skyHue = add(new NumberSetting("Sky hue", 0.6, 0.0, 1.0, 0.01));
    public final NumberSetting skySat = add(new NumberSetting("Sky saturation", 0.6, 0.0, 1.0, 0.01));
    public final NumberSetting skyBri = add(new NumberSetting("Sky brightness", 0.7, 0.0, 1.0, 0.01));
    public final NumberSetting skyStrength = add(new NumberSetting("Sky strength", 0.75, 0.0, 1.0, 0.05));
    public final BoolSetting fogFollows = add(new BoolSetting("Fog follows sky", true));
    public final BoolSetting cloudTint = add(new BoolSetting("Cloud tint", true));

    private static final class F {
        double x, y, z, px, py, pz, vx, vy, vz;
        int age, max, color;
        float size, rot, rotSpeed, phase;
    }

    private final List<F> flakes = new ArrayList<>();
    private final Random rnd = new Random();
    private int lastPreset = -1;

    public AmbienceModule() {
        super("Ambience", "Sky, weather and mood.", Category.VISUALS, false);
    }

    // ---------------------------------------------------------------- цвет неба (используют миксины)
    /** 0 — не менять. Иначе ARGB цвет, к которому подмешивается небо/облака/туман. */
    public int skyColor() {
        if (customSky.get()) return ColorUtil.hsb(skyHue.f(), skySat.f(), skyBri.f());
        if (presetSky.get()) return SKY[preset.index()];
        return 0;
    }

    public float skyStrength() { return skyStrength.f(); }

    /** Смешивает цвета, сохраняя альфу исходного. */
    public static int mix(int orig, int target, float t) {
        int a = orig & 0xFF000000;
        return a | (ColorUtil.lerp(orig | 0xFF000000, target | 0xFF000000, t) & 0xFFFFFF);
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
            double rate = switch (kind) { case SNOW -> 6.0; case LEAVES -> 2.2; case PETALS -> 2.6; case EMBERS -> 3.5; case FIREFLY -> 0.7; default -> 0.0; };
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
                case SNOW, LEAVES, PETALS -> {
                    float sway = kind == Kind.SNOW ? 0.0025f : 0.005f;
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
                if (kind == Kind.SNOW || kind == Kind.LEAVES || kind == Kind.PETALS) { it.remove(); continue; }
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
            case LEAVES, PETALS -> {
                f.y = f.py = py + 5 + rnd.nextDouble() * 9;
                f.vy = -(0.018 + rnd.nextDouble() * 0.02);
                f.size = (kind == Kind.PETALS ? 0.08f : 0.11f) + rnd.nextFloat() * 0.07f; f.max = 320;
                int[] pal = kind == Kind.PETALS ? PETAL_COLORS : LEAF_COLORS;
                f.color = pal[rnd.nextInt(pal.length)];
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

    // ---------------------------------------------------------------- частицы и сияние в мире
    @Override
    public void onWorld(WorldRenderContext ctx) {
        int pi = preset.index();
        boolean aurora = pi == AURORA;
        if (flakes.isEmpty() && !aurora) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Camera camera = ctx.camera();
        Vec3d cp = camera.getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        Matrix4f m = ms.peek().getPositionMatrix();
        Quaternionf rot = camera.getRotation();
        Kind kind = KIND[pi];
        float fa = fade.update();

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
            if (kind == Kind.LEAVES || kind == Kind.PETALS) Render3D.leaf(b, m, rot, x, y, z, f.size, r, f.color, alpha);
            else Render3D.star(b, m, rot, x, y, z, f.size, r, f.color, alpha);
        }
        if (aurora) {
            MinecraftClient mc = MinecraftClient.getInstance();
            float t = (mc.world.getTime() + td) / 20f;
            float px = (float) (mc.player.getX() - cp.x), py = (float) (mc.player.getY() - cp.y), pz = (float) (mc.player.getZ() - cp.z);
            aurora(b, m, px, py, pz, t, fa);
        }
        Render3D.end(b);
    }

    /** Северное сияние: три волнистых «занавеса» высоко над горизонтом. */
    private void aurora(BufferBuilder b, Matrix4f m, float x, float y, float z, float t, float a) {
        int n = 30;
        for (int k = 0; k < 3; k++) {
            float base = k * 2.1f + t * 0.03f;
            for (int i = 0; i < n; i++) {
                float a0 = base + i * 0.07f, a1 = base + (i + 1) * 0.07f;
                float r0 = 120f + 10f * (float) Math.sin(t * 0.4f + i * 0.5f + k);
                float r1 = 120f + 10f * (float) Math.sin(t * 0.4f + (i + 1) * 0.5f + k);
                float yb0 = 80f + k * 12f + 6f * (float) Math.sin(t * 0.6f + i * 0.4f);
                float yb1 = 80f + k * 12f + 6f * (float) Math.sin(t * 0.6f + (i + 1) * 0.4f);
                float h0 = 38f + 10f * (float) Math.sin(t * 0.5f + i * 0.3f + k * 2f);
                float h1 = 38f + 10f * (float) Math.sin(t * 0.5f + (i + 1) * 0.3f + k * 2f);
                int c0 = ColorUtil.lerp(0xFF4DFFA0, 0xFF9A6BFF, 0.5f + 0.5f * (float) Math.sin(i * 0.22f + k + t * 0.3f));
                int c1 = ColorUtil.lerp(0xFF4DFFA0, 0xFF9A6BFF, 0.5f + 0.5f * (float) Math.sin((i + 1) * 0.22f + k + t * 0.3f));
                int bot0 = ColorUtil.alpha(c0, 0.55f * a), bot1 = ColorUtil.alpha(c1, 0.55f * a);
                int top0 = ColorUtil.alpha(c0, 0f), top1 = ColorUtil.alpha(c1, 0f);
                float x0 = x + (float) Math.cos(a0) * r0, z0 = z + (float) Math.sin(a0) * r0;
                float x1 = x + (float) Math.cos(a1) * r1, z1 = z + (float) Math.sin(a1) * r1;
                b.vertex(m, x0, y + yb0, z0).color(bot0);
                b.vertex(m, x1, y + yb1, z1).color(bot1);
                b.vertex(m, x1, y + yb1 + h1, z1).color(top1);
                b.vertex(m, x0, y + yb0 + h0, z0).color(top0);
            }
        }
    }
}
