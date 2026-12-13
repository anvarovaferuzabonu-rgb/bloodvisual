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
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.PlayerListEntry;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Друзья на сервере: в сети (есть в списке игроков) или нет. Если друг рядом — показывает дистанцию. */
public final class FriendListModule extends Module {
    public final BoolSetting showOffline = add(new BoolSetting("Show offline", true));
    public final NumberSetting max = add(new NumberSetting("Max shown", 8, 1, 15, 1));

    private record Row(String name, boolean online, String info) {}

    public FriendListModule() {
        super("Friend List", "Friends online/offline on the server.", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        ClientPlayNetworkHandler nh = mc.getNetworkHandler();
        if (nh == null) return;

        Map<String, String> online = new HashMap<>();
        for (PlayerListEntry e : nh.getPlayerList()) {
            String n = e.getProfile().getName();
            online.put(n.toLowerCase(Locale.ROOT), n);
        }
        Map<String, Float> near = new HashMap<>();
        if (mc.world != null) {
            for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
                if (p != mc.player) near.put(p.getName().getString().toLowerCase(Locale.ROOT), mc.player.distanceTo(p));
            }
        }

        List<Row> rows = new ArrayList<>();
        List<String> friends = FriendManager.list();
        for (String f : friends) {
            boolean on = online.containsKey(f);
            if (!on && !showOffline.get()) continue;
            String info = on ? (near.containsKey(f) ? String.format(Locale.ROOT, "%.0fm", near.get(f)) : (Lang.ru ? "в сети" : "online"))
                             : (Lang.ru ? "не в сети" : "offline");
            rows.add(new Row(on ? online.get(f) : f, on, info));
        }
        rows.sort((x, y) -> Boolean.compare(y.online(), x.online()));
        if (rows.size() > max.i()) rows = rows.subList(0, max.i());

        String title = (Lang.ru ? "Друзья" : "Friends") + " (" + rows.stream().filter(Row::online).count() + "/" + friends.size() + ")";
        float w = Render2D.width(title) + 24f;
        for (Row r : rows) w = Math.max(w, Render2D.width(r.name()) + Render2D.width(r.info()) + 38f);
        if (friends.isEmpty()) w = Math.max(w, Render2D.width(Lang.ru ? ".friend add ник" : ".friend add name") + 24f);
        float h = 22f + Math.max(1, rows.size()) * 12f;
        float px = 8f, py = mc.getWindow().getScaledHeight() / 2f + 40f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);
        Render2D.gradientText(ctx, title, px + 10f, py + 7f, a);
        if (friends.isEmpty()) {
            Render2D.text(ctx, Lang.ru ? ".friend add ник" : ".friend add name", px + 10f, py + 21f, ColorUtil.alpha(Theme.SUB, a));
            return;
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            float ry = py + 21f + i * 12f;
            int dot = r.online() ? 0xFF6BFF8F : 0xFFFF6B7A;
            Render2D.rect(ctx, px + 10f, ry + 2f, 4f, 4f, 2f, ColorUtil.alpha(dot, a), ColorUtil.alpha(dot, a));
            Render2D.text(ctx, r.name(), px + 19f, ry, ColorUtil.alpha(r.online() ? Theme.TEXT : Theme.SUB, a));
            Render2D.text(ctx, r.info(), px + w - 10f - Render2D.width(r.info()), ry, ColorUtil.alpha(r.online() ? 0xFF6BFF8F : Theme.SUB, a));
        }
    }
}
