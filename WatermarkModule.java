package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.List;

public final class WatermarkModule extends Module {
    public final BoolSetting fps = add(new BoolSetting("FPS", true));
    public final BoolSetting ping = add(new BoolSetting("Ping", true));
    public final BoolSetting coords = add(new BoolSetting("Coordinates", true));

    private final Anim.Smooth width = new Anim.Smooth(0f, 14f);

    public WatermarkModule() {
        super("Watermark", "Compact info plate in the corner.", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();

        List<String> parts = new ArrayList<>();
        if (fps.get()) parts.add(mc.getCurrentFps() + " fps");
        if (ping.get()) {
            ClientPlayNetworkHandler h = mc.getNetworkHandler();
            PlayerListEntry e = h == null ? null : h.getPlayerListEntry(mc.player.getUuid());
            parts.add((e == null ? 0 : e.getLatency()) + " ms");
        }
        if (coords.get()) {
            parts.add(mc.player.getBlockX() + " " + mc.player.getBlockY() + " " + mc.player.getBlockZ());
        }

        final String title = "Blood Visual";
        final float pad = 10f, sep = 15f, x = 8f, y = 8f, h = 20f;
        float total = pad * 2 + 19f + Render2D.width(title);
        for (String p : parts) total += sep + Render2D.width(p);

        if (width.value < 1f) width.value = total;
        width.target = total;
        float w = width.update();
        bounds(x, y, w, h);

        Render2D.glow(ctx, x, y, w, h, 8f, 12f, 0.22f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, x, y, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, x, y, w, h, 8f, 0.55f * a);

        float ty = y + 6f;
        float cx = x + pad;
        Render2D.drop(ctx, cx + 5f, y + h / 2f, 4.6f, a);
        cx += 19f;
        Render2D.gradientText(ctx, title, cx, ty, a);
        cx += Render2D.width(title);
        for (String p : parts) {
            Render2D.rect(ctx, cx + 7f, y + 5f, 1f, h - 10f, 0f, ColorUtil.alpha(0xFFFFFFFF, 0.18f * a), ColorUtil.alpha(0xFFFFFFFF, 0.18f * a));
            cx += sep;
            Render2D.text(ctx, p, cx, ty, ColorUtil.alpha(Theme.TEXT, a));
            cx += Render2D.width(p);
        }
    }
}
