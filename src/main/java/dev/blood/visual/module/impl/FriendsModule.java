package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.render.Render3D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.social.FriendManager;
import dev.blood.visual.util.Lang;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Друзья: защита от случайного удара, подсветка кольцом и маркером, добавление колёсиком мыши (.friend add — командой). */
public final class FriendsModule extends Module {
    public final BoolSetting protect = add(new BoolSetting("Protect friends", true));
    public final BoolSetting middle = add(new BoolSetting("Middle click add", true));
    public final BoolSetting ring = add(new BoolSetting("Highlight", true));
    public final BoolSetting marker = add(new BoolSetting("Marker", true));
    public final ModeSetting color = add(new ModeSetting("Color", "Green", "Cyan", "Gold", "Client"));

    private static final float[] HUES = {0.38f, 0.52f, 0.12f};
    private boolean pickWas;

    public FriendsModule() {
        super("Friends", "Friends can't be hit and are highlighted.", Category.UTILITIES, true);
    }

    public void warn() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal(Lang.ru ? "§aЭто твой друг — удар отменён" : "§aThat's your friend — attack cancelled"), true);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        boolean pick = mc.options.pickItemKey.isPressed();
        if (middle.get() && pick && !pickWas && mc.currentScreen == null && mc.targetedEntity instanceof PlayerEntity p && p != mc.player) {
            String n = p.getName().getString();
            boolean now = !FriendManager.isFriend(n);
            if (now) FriendManager.add(n); else FriendManager.remove(n);
            mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (now ? (Lang.ru ? "Друг добавлен: §a" : "Friend added: §a") : (Lang.ru ? "Друг удалён: §c" : "Friend removed: §c")) + n), false);
        }
        pickWas = pick;
    }

    @Override
    public void onWorld(WorldRenderContext ctx) {
        if (!ring.get() && !marker.get()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        MatrixStack ms = ctx.matrixStack();
        if (ms == null) return;
        float td = ctx.tickCounter().getTickDelta(true);
        float a = fade.update();
        Vec3d cam = ctx.camera().getPos();
        Matrix4f m = ms.peek().getPositionMatrix();
        float time = (mc.world.getTime() + td) / 20f;

        if (color.index() < 3) Theme.override(HUES[color.index()]); else Theme.clearOverride();
        BufferBuilder b = Render3D.begin();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || !FriendManager.isFriend(p.getName().getString())) continue;
            Vec3d pos = p.getLerpedPos(td);
            float x = (float) (pos.x - cam.x), y = (float) (pos.y - cam.y), z = (float) (pos.z - cam.z);
            if (ring.get()) {
                Render3D.ring(b, m, x, y + 0.03f, z, 0.50f, 0.58f, 40, 0.95f * a, 0.95f * a, time * 2f);
                Render3D.ring(b, m, x, y + 0.03f, z, 0.58f, 0.85f, 40, 0.40f * a, 0f, time * 2f);
            }
            if (marker.get()) {
                float my = y + p.getHeight() + 0.55f + 0.06f * (float) Math.sin(time * 3f);
                Matrix4f l = new Matrix4f().translate(x, my, z).rotateY(time * 2f).rotateZ(0.785f).rotateX(0.785f);
                Render3D.box(b, m, l, 0.08f, 0.08f, 0.08f, Theme.accent(), a);
            }
        }
        Render3D.end(b);
        Theme.clearOverride();
    }
}
