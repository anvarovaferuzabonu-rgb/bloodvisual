package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.gui.HudEditor;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Locale;

public final class TargetHudModule extends Module {
    public final BoolSetting playersOnly = add(new BoolSetting("Players only", true));
    public final BoolSetting showArmor = add(new BoolSetting("Show armor", true));
    public final NumberSetting hold = add(new NumberSetting("Hold time (s)", 2.5, 0.5, 8.0, 0.5));

    private LivingEntity target;
    private long lastSeen;
    private int lastId = -1;
    private final Anim.Smooth show = new Anim.Smooth(0f, 12f);
    private final Anim.Smooth hp = new Anim.Smooth(0f, 9f);     // быстрая полоска
    private final Anim.Smooth trail = new Anim.Smooth(0f, 2.2f); // «хвост» урона

    public TargetHudModule() {
        super("Target HUD", "Card for the player you hit or aim at.", Category.HUD, true);
    }

    private void track(Entity e) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!(e instanceof LivingEntity le) || e == mc.player || !le.isAlive()) return;
        if (playersOnly.get() && !(e instanceof PlayerEntity)) return;
        target = le;
        lastSeen = System.currentTimeMillis();
    }

    @Override public void onAttack(Entity e) { track(e); }
    @Override public void onTick(MinecraftClient mc) { track(mc.targetedEntity); }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean visible = target != null && target.isAlive() && !target.isRemoved()
            && System.currentTimeMillis() - lastSeen < hold.get() * 1000.0;
        show.target = visible ? 1f : 0f;
        float a = show.update();
        if (HudEditor.active && (target == null || a < 0.02f)) { // заглушка, чтобы карточку можно было перетащить
            float px = mc.getWindow().getScaledWidth() / 2f + 26f, py = mc.getWindow().getScaledHeight() / 2f + 26f;
            bounds(px, py, 172f, 48f);
            Render2D.rect(ctx, px, py, 172f, 48f, 10f, ColorUtil.alpha(0xFF1B1B22, 0.78f), ColorUtil.alpha(0xFF101015, 0.86f));
            Render2D.border(ctx, px, py, 172f, 48f, 10f, 0.5f);
            Render2D.text(ctx, "Target HUD", px + 12f, py + 20f, ColorUtil.alpha(Theme.TEXT, 0.9f));
            return;
        }
        if (target == null || a < 0.02f) return;

        float max = Math.max(1f, target.getMaxHealth());
        float cur = target.getHealth() + target.getAbsorptionAmount();
        if (target.getId() != lastId) {
            lastId = target.getId();
            hp.value = hp.target = cur;
            trail.value = trail.target = cur;
        }
        hp.target = cur;
        trail.target = cur;
        float hv = hp.update(), tv = trail.update();

        final float w = 172f, h = 48f;
        float x = mc.getWindow().getScaledWidth() / 2f + 26f;
        float y = mc.getWindow().getScaledHeight() / 2f + 26f + (1f - a) * 10f;
        bounds(x, mc.getWindow().getScaledHeight() / 2f + 26f, w, h);

        Render2D.glow(ctx, x, y, w, h, 10f, 14f, 0.26f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, x, y, w, h, 10f, ColorUtil.alpha(0xFF1B1B22, 0.78f * a), ColorUtil.alpha(0xFF101015, 0.86f * a));
        Render2D.border(ctx, x, y, w, h, 10f, 0.55f * a);

        // аватар
        float ax = x + 8f, ay = y + 8f;
        Render2D.rect(ctx, ax - 1.5f, ay - 1.5f, 35f, 35f, 7f, ColorUtil.alpha(Theme.accent(), 0.9f * a), ColorUtil.alpha(Theme.accent2(), 0.9f * a));
        if (target instanceof AbstractClientPlayerEntity p) {
            PlayerSkinDrawer.draw(ctx, p.getSkinTextures(), (int) ax, (int) ay, 32);
            ctx.draw();
            if (a < 0.99f) { // у скина нет альфы — гасим плашкой цвета подложки
                Render2D.rect(ctx, ax, ay, 32f, 32f, 0f, ColorUtil.alpha(0xFF15151A, 1f - a), ColorUtil.alpha(0xFF15151A, 1f - a));
            }
        } else {
            Render2D.rect(ctx, ax, ay, 32f, 32f, 6f, ColorUtil.alpha(0xFF2A2A34, a), ColorUtil.alpha(0xFF1E1E26, a));
            String letter = target.getName().getString().substring(0, 1).toUpperCase(Locale.ROOT);
            Render2D.text(ctx, letter, ax + 16f - Render2D.width(letter) / 2f, ay + 12f, ColorUtil.alpha(Theme.TEXT, a));
        }

        // ник
        String name = target.getName().getString();
        if (name.length() > 16) name = name.substring(0, 15) + "..";
        Render2D.text(ctx, name, x + 48f, y + 8f, ColorUtil.alpha(Theme.TEXT, a));

        // полоска HP
        float bx = x + 48f, by = y + 21f, bw = w - 48f - 10f, bh = 7f;
        float hf = MathHelper.clamp(hv / max, 0f, 1f), tf = MathHelper.clamp(tv / max, 0f, 1f);
        Render2D.rect(ctx, bx, by, bw, bh, 3.5f, ColorUtil.alpha(0xFFFFFFFF, 0.10f * a), ColorUtil.alpha(0xFFFFFFFF, 0.10f * a));
        if (tf > 0.01f) {
            Render2D.rect(ctx, bx, by, Math.max(bh, bw * tf), bh, 3.5f, ColorUtil.alpha(0xFFFFFFFF, 0.28f * a), ColorUtil.alpha(0xFFFFFFFF, 0.28f * a));
        }
        if (hf > 0.01f) {
            float fw = Math.max(bh, bw * hf);
            Render2D.glow(ctx, bx, by, fw, bh, 3.5f, 6f, 0.30f * a, Theme.accent(), Theme.accent2());
            Render2D.rect(ctx, bx, by, fw, bh, 3.5f, ColorUtil.alpha(Theme.accent(), a),
                ColorUtil.alpha(ColorUtil.lerp(Theme.accent(), Theme.accent2(), hf), a));
        }

        // броня + число HP
        if (showArmor.get()) {
            int armor = target.getArmor();
            for (int i = 0; i < 10; i++) {
                float px = bx + i * 9f, py = y + 33f;
                float fill = armor >= (i + 1) * 2 ? 1f : (armor == i * 2 + 1 ? 0.5f : 0f);
                int c = ColorUtil.lerp(0x24FFFFFF, Theme.gradient(i / 9f), fill);
                Render2D.rect(ctx, px, py, 7f, 7f, 2.5f, ColorUtil.alpha(c, a), ColorUtil.alpha(c, a));
            }
        }
        String hpText = String.format(Locale.ROOT, "%.1f", cur);
        Render2D.text(ctx, hpText, x + w - 10f - Render2D.width(hpText), y + 32f, ColorUtil.alpha(Theme.SUB, a));
    }
}
