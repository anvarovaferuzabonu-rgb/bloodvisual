package dev.blood.visual.module.impl;

import dev.blood.visual.gui.HudEditor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.effect.StatusEffectInstance;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** Активные баффы/дебаффы с оставшимся временем. Можно перетаскивать и менять размер в открытом чате. */
public final class EffectsHudModule extends Module {
    public final BoolSetting hideAmbient = add(new BoolSetting("Hide beacon effects", false));

    private static final String[] ROMAN = {"", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    public EffectsHudModule() {
        super("Effects HUD", "Active potion effects with timers.", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        List<StatusEffectInstance> list = new ArrayList<>(mc.player.getStatusEffects());
        if (hideAmbient.get()) list.removeIf(StatusEffectInstance::isAmbient);
        list.sort(Comparator.comparingInt(StatusEffectInstance::getDuration));
        boolean preview = list.isEmpty();
        if (preview && !HudEditor.active) return;

        List<String[]> rows = new ArrayList<>();
        List<Integer> cols = new ArrayList<>();
        if (preview) {
            rows.add(new String[]{Lang.ru ? "Эффекты" : "Effects", "00:00"});
            cols.add(0xFF8E8EA0);
        }
        for (StatusEffectInstance e : list) {
            String name = e.getEffectType().value().getName().getString();
            int amp = e.getAmplifier();
            if (amp > 0) name += " " + (amp < ROMAN.length ? ROMAN[amp] : String.valueOf(amp + 1));
            String time;
            if (e.isInfinite()) time = "inf";
            else { int s = e.getDuration() / 20; time = String.format(Locale.ROOT, "%d:%02d", s / 60, s % 60); }
            rows.add(new String[]{name, time});
            cols.add(e.getEffectType().value().isBeneficial() ? 0xFF6BFF8F : 0xFFFF6B7A);
        }

        float w = 110f;
        for (String[] r : rows) w = Math.max(w, Render2D.width(r[0]) + Render2D.width(r[1]) + 34f);
        float h = 10f + rows.size() * 13f;
        float px = 8f, py = mc.getWindow().getScaledHeight() / 2f - h / 2f - 20f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);
        for (int i = 0; i < rows.size(); i++) {
            float ry = py + 7f + i * 13f;
            Render2D.rect(ctx, px + 9f, ry + 2f, 4f, 4f, 2f, ColorUtil.alpha(cols.get(i), a), ColorUtil.alpha(cols.get(i), a));
            Render2D.text(ctx, rows.get(i)[0], px + 18f, ry, ColorUtil.alpha(Theme.TEXT, a));
            Render2D.text(ctx, rows.get(i)[1], px + w - 9f - Render2D.width(rows.get(i)[1]), ry, ColorUtil.alpha(Theme.SUB, a));
        }
    }
}
