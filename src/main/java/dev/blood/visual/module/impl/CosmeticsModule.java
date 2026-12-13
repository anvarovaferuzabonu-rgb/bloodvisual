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
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Косметика на игроке: нимб, рога, корона, крылья, мечи за спиной, клинки вокруг. Видишь только ты (3-е лицо). */
public final class CosmeticsModule extends Module {
    public final ModeSetting head = add(new ModeSetting("Head", "None", "Halo", "Horns", "Crown"));
    public final ModeSetting back = add(new ModeSetting("Back", "None", "Angel Wings", "Demon Wings", "Katana", "Greatsword", "Scythe"));
    public final ModeSetting aura = add(new ModeSetting("Aura", "None", "Orbiting Blades", "Pulse Rings"));
    public final NumberSetting scale = add(new NumberSetting("Scale", 1.0, 0.6, 1.6, 0.05));
    public final BoolSetting clientColor = add(new BoolSetting("Client color", true));
    public final NumberSetting hue = add(new NumberSetting("Hue", 0.0, 0.0, 1.0, 0.01));

    private static final int STEEL = 0xFFD9DEE8, DARK = 0xFF22232B, GOLD = 0xFFFFC83D;

    public CosmeticsModule() {
        super("Cosmetics", "Halo, horns, wings, back swords, orbiting blades (only you see them).", Category.VISUALS, false);
    }

    @Override
    public void onWorld(WorldRenderContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null || mc.options.getPerspective().isFirstPerson()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        if (head.index() == 0 && back.index() == 0 && aura.index() == 0) return;

        float td = ctx.tickCounter().getTickDelta(true);
        float a = fade.update();
        ClientPlayerEntity p = mc.player;
        Vec3d cam = ctx.camera().getPos(), pos = p.getLerpedPos(td);
        float x = (float) (pos.x - cam.x), y = (float) (pos.y - cam.y), z = (float) (pos.z - cam.z);
        float yaw = MathHelper.lerpAngleDegrees(td, p.prevBodyYaw, p.bodyYaw) * (float) (Math.PI / 180.0);
        float time = (mc.world.getTime() + td) / 20f;
        float s = scale.f();
        float eye = p.getEyeHeight(p.getPose());
        float phase = time * 1.4f;
        Matrix4f m = ms.peek().getPositionMatrix();
        Matrix4f base = new Matrix4f().translate(x, y, z).rotateY(-yaw);

        if (!clientColor.get()) Theme.override(hue.f());
        int acc = Theme.accent(), acc2 = Theme.accent2();
        BufferBuilder b = Render3D.begin();

        // ---- голова
        float top = eye + 0.30f;
        switch (head.index()) {
            case 1 -> {
                float hy = top + 0.10f + 0.03f * (float) Math.sin(time * 2.0);
                Render3D.ring(b, m, x, y + hy, z, 0.24f * s, 0.30f * s, 40, 0.95f * a, 0.95f * a, phase);
                Render3D.ring(b, m, x, y + hy, z, 0.30f * s, 0.46f * s, 40, 0.45f * a, 0f, phase);
            }
            case 2 -> {
                for (int side = -1; side <= 1; side += 2) {
                    Matrix4f l1 = new Matrix4f(base).translate(side * 0.17f * s, (eye + 0.20f) * 1f, 0f).rotateZ(-side * 0.35f);
                    Render3D.box(b, m, l1, 0.03f * s, 0.08f * s, 0.03f * s, acc2, a);
                    Matrix4f l2 = new Matrix4f(base).translate(side * 0.23f * s, (eye + 0.33f), 0f).rotateZ(-side * 0.75f);
                    Render3D.box(b, m, l2, 0.022f * s, 0.07f * s, 0.022f * s, acc, a);
                }
            }
            case 3 -> {
                Render3D.ring(b, m, x, y + top - 0.02f, z, 0.22f * s, 0.27f * s, 32, 0.95f * a, 0.95f * a, phase);
                for (int i = 0; i < 6; i++) {
                    double ang = i * Math.PI * 2 / 6 + yaw;
                    Matrix4f l = new Matrix4f().translate(x + (float) Math.cos(ang) * 0.245f * s, y + top + 0.05f * s, z + (float) Math.sin(ang) * 0.245f * s);
                    Render3D.box(b, m, l, 0.022f * s, 0.07f * s, 0.022f * s, GOLD, a);
                }
            }
            default -> {}
        }

        // ---- спина
        int bk = back.index();
        if (bk == 1 || bk == 2) {
            boolean angel = bk == 1;
            int col = angel ? 0xFFF4F6FF : 0xFF3A0A12;
            int tip = angel ? acc : acc2;
            float flap = 0.12f * (float) Math.sin(time * 3.0);
            for (int side = -1; side <= 1; side += 2) {
                for (int i = 0; i < 4; i++) {
                    Matrix4f l = new Matrix4f(base).translate(side * 0.10f * s, 1.38f * s, -0.17f * s)
                        .rotateY(side * (0.55f + flap + i * 0.04f))
                        .rotateZ(side * (0.55f - i * 0.30f))
                        .translate(side * (0.20f + 0.05f * (3 - i)) * s, 0f, 0f);
                    float len = (0.20f + 0.05f * (3 - i)) * s;
                    Render3D.box(b, m, l, len, 0.045f * s, 0.008f * s, i % 2 == 0 ? col : tip, 0.92f * a);
                }
            }
        } else if (bk == 3) {
            sword(b, m, new Matrix4f(base).translate(0.04f * s, 1.12f * s, -0.18f * s).rotateZ(0.75f), 0.34f * s, 0.016f * s, 0.011f * s, STEEL, acc, a);
        } else if (bk == 4) {
            sword(b, m, new Matrix4f(base).translate(0.0f, 1.10f * s, -0.19f * s).rotateZ(-0.62f), 0.50f * s, 0.055f * s, 0.016f * s, STEEL, acc2, a);
        } else if (bk == 5) {
            Matrix4f l = new Matrix4f(base).translate(0.08f * s, 1.05f * s, -0.19f * s).rotateZ(0.35f);
            Render3D.box(b, m, l, 0.014f * s, 0.62f * s, 0.014f * s, DARK, a);
            Matrix4f bl = new Matrix4f(l).translate(-0.17f * s, 0.62f * s, 0f).rotateZ(0.55f);
            Render3D.box(b, m, bl, 0.20f * s, 0.028f * s, 0.008f * s, STEEL, a);
            Render3D.box(b, m, new Matrix4f(bl).translate(-0.15f * s, 0f, 0f), 0.06f * s, 0.016f * s, 0.009f * s, acc, a);
        }

        // ---- аура
        if (aura.index() == 1) {
            for (int i = 0; i < 3; i++) {
                double ang = time * 2.2 + i * Math.PI * 2 / 3;
                Matrix4f l = new Matrix4f().translate(x + (float) Math.cos(ang) * 0.9f * s, y + 1.0f * s + 0.12f * (float) Math.sin(time * 3 + i), z + (float) Math.sin(ang) * 0.9f * s)
                    .rotateY((float) (-ang)).rotateZ(0.25f);
                Render3D.box(b, m, l, 0.02f * s, 0.20f * s, 0.008f * s, STEEL, a);
                Render3D.box(b, m, new Matrix4f(l).translate(0f, -0.22f * s, 0f), 0.03f * s, 0.02f * s, 0.012f * s, acc, a);
            }
        } else if (aura.index() == 2) {
            for (int i = 0; i < 2; i++) {
                float f = (time * 0.6f + i * 0.5f) % 1f;
                float r = 0.3f + 1.3f * f * s;
                Render3D.ring(b, m, x, y + 0.03f, z, r - 0.03f, r + 0.03f, 56, (1f - f) * a, (1f - f) * a, phase);
                Render3D.ring(b, m, x, y + 0.03f, z, r + 0.03f, r + 0.22f, 56, 0.45f * (1f - f) * a, 0f, phase);
            }
        }

        Render3D.end(b);
        Theme.clearOverride();
    }

    /** Меч: клинок + гарда + рукоять. origin — основание рукояти, клинок растёт вверх по Y. */
    private void sword(BufferBuilder b, Matrix4f m, Matrix4f origin, float halfLen, float halfW, float halfT, int blade, int accent, float a) {
        Render3D.box(b, m, new Matrix4f(origin).translate(0f, halfLen + 0.10f, 0f), halfW, halfLen, halfT, blade, a);
        Render3D.box(b, m, new Matrix4f(origin).translate(0f, halfLen * 2f + 0.17f, 0f), halfW * 0.6f, 0.012f, halfT * 0.7f, accent, a);
        Render3D.box(b, m, new Matrix4f(origin).translate(0f, 0.10f, 0f), halfW * 2.4f + 0.02f, 0.014f, halfT + 0.012f, accent, a);
        Render3D.box(b, m, new Matrix4f(origin).translate(0f, 0.02f, 0f), 0.014f, 0.08f, 0.014f, DARK, a);
    }
}
