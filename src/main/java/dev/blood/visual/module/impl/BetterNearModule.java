package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.social.FriendManager;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Список игроков рядом (в пределах загруженной территории) с дистанцией 10–80 блоков. */
public final class BetterNearModule extends Module {
    public final NumberSetting range = add(new NumberSetting("Range (blocks)", 40, 10, 80, 5));
    public final NumberSetting max = add(new NumberSetting("Max players", 6, 1, 12, 1));
    public final BoolSetting health = add(new BoolSetting("Show health", true));

    private record Near(String name, float dist, float hp) {}

    public BetterNearModule() {
        super("Better Near", "Lists nearby players with distance (10-80 blocks).", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null) return;
        float a = fade.update();

        List<Near> list = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            float d = mc.player.distanceTo(p);
            if (d <= range.f()) list.add(new Near(p.getName().getString(), d, p.getHealth()));
        }
        list.sort(Comparator.comparingDouble(Near::dist));
        if (list.size() > max.i()) list = list.subList(0, max.i());

        String title = (Lang.ru ? "Рядом" : "Nearby") + " (" + list.size() + ")";
        float w = Render2D.width(title) + 20f;
        for (Near n : list) {
            String row = n.name() + "  " + String.format(Locale.ROOT, "%.0f", n.dist()) + "m" + (health.get() ? "  " + Math.round(n.hp()) : "");
            w = Math.max(w, Render2D.width(row) + 20f);
        }
        float h = 22f + list.size() * 12f;
        float px = 8f, py = 34f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);
        Render2D.gradientText(ctx, title, px + 10f, py + 7f, a);

        for (int i = 0; i < list.size(); i++) {
            Near n = list.get(i);
            float ry = py + 21f + i * 12f;
            float t = Math.min(1f, n.dist() / range.f());
            int dc = ColorUtil.lerp(0xFFFF4D5E, 0xFF9AA0B5, t); // ближе — краснее
            boolean fr = FriendManager.isFriend(n.name());
            Render2D.text(ctx, (fr ? "[F] " : "") + n.name(), px + 10f, ry, ColorUtil.alpha(fr ? 0xFF6BFF8F : Theme.TEXT, a));
            String right = String.format(Locale.ROOT, "%.0fm", n.dist()) + (health.get() ? "  " + Math.round(n.hp()) : "");
            Render2D.text(ctx, right, px + w - 10f - Render2D.width(right), ry, ColorUtil.alpha(dc, a));
        }
    }
}
