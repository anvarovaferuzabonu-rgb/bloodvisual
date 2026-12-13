package dev.blood.visual.module.impl;

import dev.blood.visual.gui.HudEditor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.TextSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.social.GpsManager;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** GPS-метки: плашка со стрелками и дистанцией + световой луч в мире. Метки ставятся командой .gps add или словом-триггером. */
public final class GpsModule extends Module {
    public final BoolSetting beam = add(new BoolSetting("Beam", true));
    public final BoolSetting arrows = add(new BoolSetting("Arrows", true));
    public final NumberSetting max = add(new NumberSetting("Max shown", 4, 1, 8, 1));
    public final BoolSetting arrival = add(new BoolSetting("Remove on arrival", false));
    public final NumberSetting arrivalRadius = add(new NumberSetting("Arrival radius", 5, 2, 30, 1));
    public final TextSetting triggers = add(new TextSetting("Trigger words", "көрді, көрдім, корді, kordi"));
    public final BoolSetting sendToo = add(new BoolSetting("Send message too", false));

    public GpsModule() {
        super("GPS", "Waypoints by coordinates: .gps add, arrow and beam.", Category.HUD, true);
    }

    private static double hdist(GpsManager.Point p, MinecraftClient mc) {
        return Math.hypot(p.x + 0.5 - mc.player.getX(), p.z + 0.5 - mc.player.getZ());
    }

    // ---------------------------------------------------------------- слово-триггер в чате («көрді» и т.п.)
    /** true — сообщение перехвачено (на сервер не отправляем). */
    public boolean tryTrigger(String message) {
        if (!isEnabled()) return false;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return false;
        String[] t = message.trim().split("\\s+", 2);
        String first = t[0].toLowerCase(Locale.ROOT);
        boolean hit = false;
        for (String w : triggers.get().split("[,;]")) if (!w.trim().isEmpty() && first.equals(w.trim().toLowerCase(Locale.ROOT))) { hit = true; break; }
        if (!hit) return false;

        int x, y, z;
        String name = t.length > 1 ? t[1].trim() : "";
        Entity te = mc.targetedEntity;
        if (te != null) {
            x = te.getBlockX(); y = te.getBlockY(); z = te.getBlockZ();
            if (name.isEmpty()) name = te.getName().getString();
        } else {
            HitResult hr = mc.getCameraEntity() == null ? null : mc.getCameraEntity().raycast(300.0, 1f, false);
            if (hr != null && hr.getType() == HitResult.Type.BLOCK) {
                var bp = ((BlockHitResult) hr).getBlockPos();
                x = bp.getX(); y = bp.getY() + 1; z = bp.getZ();
            } else {
                x = mc.player.getBlockX(); y = mc.player.getBlockY(); z = mc.player.getBlockZ();
            }
        }
        if (name.isEmpty()) name = "Көрді " + (GpsManager.allPoints().size() + 1);
        GpsManager.add(new GpsManager.Point(name, x, y, z, GpsManager.currentDim()));
        mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? "Метка " : "Waypoint ") + "§a" + name + "§f: " + x + " " + y + " " + z), false);
        return !sendToo.get();
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (!arrival.get() || mc.player == null) return;
        String dim = GpsManager.currentDim();
        for (GpsManager.Point p : new ArrayList<>(GpsManager.allPoints())) {
            if (dim.equals(p.dim) && hdist(p, mc) <= arrivalRadius.get()) {
                GpsManager.remove(p);
                mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? "Ты на месте: " : "Arrived: ") + "§a" + p.name), false);
            }
        }
    }

    // ---------------------------------------------------------------- HUD
    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        List<GpsManager.Point> pts = new ArrayList<>(GpsManager.here());
        pts.sort(Comparator.comparingDouble(p -> hdist(p, mc)));
        if (pts.size() > max.i()) pts = pts.subList(0, max.i());
        if (pts.isEmpty() && !HudEditor.active) return;

        String title = "GPS";
        float w = 150f;
        for (GpsManager.Point p : pts) w = Math.max(w, Render2D.width(p.name) + 74f);
        float h = 22f + Math.max(1, pts.size()) * 16f;
        float px = (mc.getWindow().getScaledWidth() - w) / 2f, py = 8f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.2f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);
        Render2D.gradientText(ctx, title, px + 10f, py + 7f, a);

        if (pts.isEmpty()) {
            Render2D.text(ctx, Lang.ru ? "Нет меток: .gps add" : "No waypoints: .gps add", px + 10f, py + 22f, ColorUtil.alpha(Theme.SUB, a));
            return;
        }
        for (int i = 0; i < pts.size(); i++) {
            GpsManager.Point p = pts.get(i);
            float ry = py + 22f + i * 16f;
            double d = hdist(p, mc);
            if (arrows.get()) {
                double yawTo = Math.toDegrees(Math.atan2(-(p.x + 0.5 - mc.player.getX()), p.z + 0.5 - mc.player.getZ()));
                float rel = MathHelper.wrapDegrees((float) yawTo - mc.player.getYaw());
                Render2D.arrow(ctx, px + 16f, ry + 4f, 6f, (float) Math.toRadians(rel), ColorUtil.alpha(Theme.accent(), a));
            }
            Render2D.text(ctx, p.name, px + 30f, ry, ColorUtil.alpha(Theme.TEXT, a));
            String dist = String.format(Locale.ROOT, "%.0f m", d);
            Render2D.text(ctx, dist, px + w - 10f - Render2D.width(dist), ry, ColorUtil.alpha(Theme.SUB, a));
        }
    }

    // ---------------------------------------------------------------- луч в мире
    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (!beam.get()) return;
        List<GpsManager.Point> pts = GpsManager.here();
        if (pts.isEmpty()) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        Vec3d cam = ctx.camera().getPos();
        Matrix4f m = ms.peek().getPositionMatrix();
        float a = fade.update();
        float phase = (MinecraftClient.getInstance().world.getTime() + ctx.tickCounter().getTickDelta(true)) * 0.05f;

        BufferBuilder b = Render3D.begin();
        for (GpsManager.Point p : pts) {
            float x = (float) (p.x + 0.5 - cam.x), y = (float) (p.y - cam.y), z = (float) (p.z + 0.5 - cam.z);
            Render3D.beam(b, m, x, y - 1f, z, 0.36f, 140f, 0.28f * a, 0f, phase);
            Render3D.beam(b, m, x, y - 1f, z, 0.12f, 140f, 0.85f * a, 0.05f * a, phase);
            Render3D.ring(b, m, x, y + 0.05f, z, 0.45f, 0.62f, 40, 0.9f * a, 0.9f * a, phase * 3f);
            Render3D.ring(b, m, x, y + 0.05f, z, 0.62f, 1.0f, 40, 0.4f * a, 0f, phase * 3f);
        }
        Render3D.end(b);
    }
}
