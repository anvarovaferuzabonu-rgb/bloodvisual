package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Эффект при смерти цели: разрыв на куски, душа, молния или кровавый взрыв. Видишь только ты. */
public final class KillEffectModule extends Module {
    public final ModeSetting mode = add(new ModeSetting("Mode", "Shatter", "Soul", "Lightning", "Blood Burst"));
    public final BoolSetting onlyMine = add(new BoolSetting("Only my kills", true));
    public final NumberSetting size = add(new NumberSetting("Size", 1.0, 0.5, 2.0, 0.1));
    public final BoolSetting sound = add(new BoolSetting("Sound", true));
    public final BoolSetting clientColor = add(new BoolSetting("Client color", false));
    public final NumberSetting hue = add(new NumberSetting("Hue", 0.99, 0.0, 1.0, 0.01));

    private static final int[] BLOOD = {0xFFB3122B, 0xFF7A0A18, 0xFFE0303F, 0xFF5A0610};

    private static final class Piece {
        double x, y, z, vx, vy, vz;
        float rx, ry, rz, srx, sry, srz, size;
        int color;
        boolean star;
    }

    private static final class Fx {
        int type, age, max;
        double x, y, z;
        float w, h, yaw;
        float[] bx = new float[0], bz = new float[0];
        final List<Piece> pieces = new ArrayList<>();
    }

    private final Map<Integer, Integer> recent = new HashMap<>();
    private final Set<Integer> fired = new HashSet<>();
    private final List<Fx> fxs = new ArrayList<>();
    private final Random rnd = new Random();
    private int tick;

    public KillEffectModule() {
        super("Kill Effect", "Effect when a target dies.", Category.VISUALS, true);
    }

    @Override public void onDisable() { fxs.clear(); }

    @Override
    public void onAttack(Entity e) {
        if (e instanceof LivingEntity) recent.put(e.getId(), tick);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        tick++;
        if (mc.world == null) return;

        List<LivingEntity> check = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) if (p != mc.player) check.add(p);
        Iterator<Map.Entry<Integer, Integer>> it = recent.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, Integer> en = it.next();
            if (tick - en.getValue() > 300) { it.remove(); continue; }
            Entity e = mc.world.getEntityById(en.getKey());
            if (e instanceof LivingEntity le && !check.contains(le)) check.add(le);
        }
        for (LivingEntity le : check) {
            int id = le.getId();
            boolean dead = le.getHealth() <= 0f || le.isDead();
            if (dead) {
                if (fired.add(id)) {
                    boolean mine = recent.containsKey(id) && tick - recent.get(id) <= 120;
                    if (!onlyMine.get() || mine) spawn(le);
                }
            } else {
                fired.remove(id);
            }
        }
        if (fired.size() > 200) fired.clear();

        for (Fx fx : fxs) {
            fx.age++;
            for (Piece p : fx.pieces) {
                p.vy -= fx.type == 3 ? 0.012 : 0.022;
                p.vx *= 0.96; p.vz *= 0.96;
                double nx = p.x + p.vx, ny = p.y + p.vy, nz = p.z + p.vz;
                BlockPos bp = BlockPos.ofFloored(nx, ny, nz);
                BlockState st = mc.world.getBlockState(bp);
                if (!st.getCollisionShape(mc.world, bp).isEmpty()) {
                    p.vy = -p.vy * 0.35; p.vx *= 0.6; p.vz *= 0.6; p.srx *= 0.5; p.sry *= 0.5; p.srz *= 0.5;
                } else {
                    p.x = nx; p.y = ny; p.z = nz;
                }
            }
        }
        fxs.removeIf(f -> f.age >= f.max);
    }

    private void play(String id, float vol, float pitch) {
        if (!sound.get()) return;
        SoundEvent ev = SoundEvent.of(Identifier.ofVanilla(id));
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(ev, pitch, vol));
    }

    private void spawn(LivingEntity le) {
        Fx fx = new Fx();
        fx.type = mode.index();
        Vec3d pos = le.getPos();
        fx.x = pos.x; fx.y = pos.y; fx.z = pos.z;
        fx.w = Math.max(0.4f, le.getWidth()); fx.h = Math.max(0.6f, le.getHeight());
        fx.yaw = (float) Math.toRadians(-le.getBodyYaw());
        float s = size.f();
        switch (fx.type) {
            case 0 -> {
                fx.max = 55;
                for (int i = 0; i < 28; i++) {
                    Piece p = new Piece();
                    p.x = fx.x + (rnd.nextDouble() - 0.5) * fx.w;
                    p.y = fx.y + rnd.nextDouble() * fx.h;
                    p.z = fx.z + (rnd.nextDouble() - 0.5) * fx.w;
                    double dx = p.x - fx.x, dz = p.z - fx.z, len = Math.max(0.05, Math.hypot(dx, dz));
                    double sp = 0.07 + rnd.nextDouble() * 0.16;
                    p.vx = dx / len * sp; p.vz = dz / len * sp; p.vy = 0.05 + rnd.nextDouble() * 0.20;
                    p.size = (0.05f + rnd.nextFloat() * 0.11f) * s;
                    p.rx = rnd.nextFloat() * 6f; p.ry = rnd.nextFloat() * 6f; p.rz = rnd.nextFloat() * 6f;
                    p.srx = (rnd.nextFloat() - 0.5f) * 0.5f; p.sry = (rnd.nextFloat() - 0.5f) * 0.5f; p.srz = (rnd.nextFloat() - 0.5f) * 0.5f;
                    p.color = BLOOD[rnd.nextInt(BLOOD.length)];
                    fx.pieces.add(p);
                }
                for (int i = 0; i < 14; i++) fx.pieces.add(starPiece(fx, 0.03f * s, 0.09f * s, 0.10, 0xFFE0303F));
                play("entity.generic.explode", 0.5f, 1.5f);
            }
            case 1 -> { fx.max = 75; play("entity.vex.charge", 0.7f, 1.3f); }
            case 2 -> {
                fx.max = 16;
                int n = 13;
                fx.bx = new float[n + 1]; fx.bz = new float[n + 1];
                for (int i = 1; i <= n; i++) {
                    fx.bx[i] = fx.bx[i - 1] + (rnd.nextFloat() - 0.5f) * 1.6f;
                    fx.bz[i] = fx.bz[i - 1] + (rnd.nextFloat() - 0.5f) * 1.6f;
                }
                // последняя точка приходится ровно на цель
                float ex = fx.bx[n], ez = fx.bz[n];
                for (int i = 0; i <= n; i++) { fx.bx[i] -= ex * i / n; fx.bz[i] -= ez * i / n; }
                play("entity.lightning_bolt.thunder", 0.35f, 1.1f);
            }
            default -> {
                fx.max = 45;
                for (int i = 0; i < 44; i++) fx.pieces.add(starPiece(fx, 0.04f * s, 0.12f * s, 0.22, i % 3 == 0 ? 0xFF7A0A18 : 0xFFE0303F));
                play("entity.generic.splash", 0.8f, 0.8f);
            }
        }
        fxs.add(fx);
    }

    private Piece starPiece(Fx fx, float min, float max, double speed, int color) {
        Piece p = new Piece();
        p.star = true;
        p.x = fx.x + (rnd.nextDouble() - 0.5) * fx.w * 0.6;
        p.y = fx.y + fx.h * (0.3 + rnd.nextDouble() * 0.6);
        p.z = fx.z + (rnd.nextDouble() - 0.5) * fx.w * 0.6;
        double th = rnd.nextDouble() * Math.PI * 2, ph = Math.acos(2 * rnd.nextDouble() - 1), sp = (0.4 + rnd.nextDouble() * 0.6) * speed;
        p.vx = Math.sin(ph) * Math.cos(th) * sp; p.vy = Math.abs(Math.cos(ph)) * sp + 0.04; p.vz = Math.sin(ph) * Math.sin(th) * sp;
        p.size = min + rnd.nextFloat() * (max - min);
        p.color = color;
        p.rx = rnd.nextFloat() * 6f; p.srx = (rnd.nextFloat() - 0.5f) * 0.4f;
        return p;
    }

    // ---------------------------------------------------------------- рендер
    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (fxs.isEmpty()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Vec3d cp = ctx.camera().getPos();
        float td = ctx.tickCounter().getTickDelta(true);
        Matrix4f m = ms.peek().getPositionMatrix();
        Quaternionf cam = ctx.camera().getRotation();

        if (clientColor.get()) Theme.clearOverride(); else Theme.override(hue.f());
        BufferBuilder b = Render3D.begin();
        for (Fx fx : fxs) {
            float t = Math.min(1f, (fx.age + td) / fx.max);
            float fadeOut = 1f - Math.max(0f, (t - 0.65f) / 0.35f);
            float x = (float) (fx.x - cp.x), y = (float) (fx.y - cp.y), z = (float) (fx.z - cp.z);
            switch (fx.type) {
                case 0 -> {
                    for (Piece p : fx.pieces) {
                        float px = (float) (p.x + p.vx * td - cp.x), py = (float) (p.y + p.vy * td - cp.y), pz = (float) (p.z + p.vz * td - cp.z);
                        if (p.star) {
                            Render3D.star(b, m, cam, px, py, pz, p.size, p.rx + p.srx * (fx.age + td), p.color, fadeOut);
                        } else {
                            float age = fx.age + td;
                            Matrix4f l = new Matrix4f().translate(px, py, pz).rotateXYZ(p.rx + p.srx * age, p.ry + p.sry * age, p.rz + p.srz * age);
                            Render3D.box(b, m, l, p.size, p.size * 0.8f, p.size * 0.9f, p.color, fadeOut);
                        }
                    }
                    Render3D.ring(b, m, x, y + 0.03f, z, 0.2f + t * 1.6f, 0.26f + t * 1.6f, 40, 0.7f * (1f - t), 0.7f * (1f - t), t * 6f);
                }
                case 1 -> soul(b, m, cam, fx, x, y, z, t);
                case 2 -> lightning(b, m, fx, x, y, z, t);
                default -> {
                    for (Piece p : fx.pieces) {
                        float px = (float) (p.x + p.vx * td - cp.x), py = (float) (p.y + p.vy * td - cp.y), pz = (float) (p.z + p.vz * td - cp.z);
                        Render3D.star(b, m, cam, px, py, pz, p.size, p.rx + p.srx * (fx.age + td), p.color, fadeOut);
                    }
                    Render3D.ring(b, m, x, y + 0.03f, z, 0.2f + t * 2.4f, 0.3f + t * 2.4f, 48, 0.8f * (1f - t), 0.8f * (1f - t), t * 5f);
                    Render3D.ring(b, m, x, y + 0.03f, z, 0.3f + t * 2.4f, 0.7f + t * 2.4f, 48, 0.35f * (1f - t), 0f, t * 5f);
                }
            }
        }
        Render3D.end(b);
        Theme.clearOverride();
    }

    private void soul(BufferBuilder b, Matrix4f m, Quaternionf cam, Fx fx, float x, float y, float z, float t) {
        float rise = t * 2.8f, ga = (1f - t) * 0.45f;
        Matrix4f g = new Matrix4f().translate(x, y + rise, z).rotateY(fx.yaw);
        Render3D.box(b, m, new Matrix4f(g).translate(0f, fx.h * 0.88f, 0f), 0.22f, 0.22f, 0.22f, 0xFFD8F4FF, ga);
        Render3D.box(b, m, new Matrix4f(g).translate(0f, fx.h * 0.42f, 0f), 0.24f, fx.h * 0.28f, 0.12f, 0xFFD8F4FF, ga * 0.9f);
        for (int i = 0; i < 18; i++) {
            float u = t - i * 0.022f;
            if (u < 0f || u > 1f) continue;
            double ang = u * 11.0 + i * 0.6;
            float rad = 0.5f * (1f - u * 0.4f);
            float sy = fx.h * 0.4f + u * 3.4f;
            int col = ColorUtil.lerp(0xFFBFEFFF, Theme.accent(), u);
            Render3D.star(b, m, cam, x + (float) Math.cos(ang) * rad, y + sy, z + (float) Math.sin(ang) * rad, 0.11f * (1f - u * 0.5f), (float) ang, col, 1f - u);
        }
        Render3D.star(b, m, cam, x, y + fx.h * 0.9f + rise * 1.3f, z, 0.24f, t * 4f, 0xFFFFFFFF, 1f - t);
    }

    private void lightning(BufferBuilder b, Matrix4f m, Fx fx, float x, float y, float z, float t) {
        float flash = t < 0.4f ? 1f : Math.max(0f, 1f - (t - 0.4f) / 0.6f);
        int n = fx.bx.length - 1;
        float top = 38f, seg = top / n;
        for (int i = 0; i < n; i++) {
            float y0 = y + top - i * seg, y1 = y0 - seg;
            float x0 = x + fx.bx[i], x1 = x + fx.bx[i + 1], z0 = z + fx.bz[i], z1 = z + fx.bz[i + 1];
            Matrix4f v = new Matrix4f().translate((x0 + x1) / 2f, (y0 + y1) / 2f, (z0 + z1) / 2f);
            Render3D.box(b, m, v, 0.28f, seg / 2f + 0.05f, 0.28f, Theme.accent(), 0.30f * flash);
            Render3D.box(b, m, v, 0.07f, seg / 2f + 0.05f, 0.07f, 0xFFFFFFFF, flash);
            Matrix4f j = new Matrix4f().translate((x0 + x1) / 2f, y1, (z0 + z1) / 2f);
            Render3D.box(b, m, j, Math.abs(x1 - x0) / 2f + 0.07f, 0.07f, Math.abs(z1 - z0) / 2f + 0.07f, 0xFFFFFFFF, flash);
        }
        Render3D.ring(b, m, x, y + 0.03f, z, 0.1f + t * 2.2f, 0.2f + t * 2.2f, 40, 0.9f * flash, 0.9f * flash, t * 8f);
    }
}
