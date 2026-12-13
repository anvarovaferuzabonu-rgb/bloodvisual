package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class CoordinatesModule extends Module {
    public final BoolSetting facing = add(new BoolSetting("Show facing", true));
    public final BoolSetting nether = add(new BoolSetting("Nether coords", true));
    public final BoolSetting decimals = add(new BoolSetting("Decimals", false));

    public CoordinatesModule() {
        super("Coordinates", "XYZ, facing direction and Nether coordinates.", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        double x = mc.player.getX(), y = mc.player.getY(), z = mc.player.getZ();
        String f = decimals.get() ? "%.1f" : "%.0f";
        List<String> lines = new ArrayList<>();
        lines.add(String.format(Locale.ROOT, "XYZ  " + f + "  " + f + "  " + f, x, y, z));
        if (facing.get()) lines.add(mc.player.getHorizontalFacing().name());
        if (nether.get()) lines.add(String.format(Locale.ROOT, "Nether  " + f + "  " + f, x / 8.0, z / 8.0));

        float w = 0f;
        for (String s : lines) w = Math.max(w, Render2D.width(s));
        w += 20f;
        float h = 12f + lines.size() * 12f;
        float px = 8f, py = mc.getWindow().getScaledHeight() - h - 8f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);
        for (int i = 0; i < lines.size(); i++) {
            Render2D.text(ctx, lines.get(i), px + 10f, py + 8f + i * 12f,
                ColorUtil.alpha(i == 0 ? Theme.TEXT : Theme.SUB, a));
        }
    }
}
