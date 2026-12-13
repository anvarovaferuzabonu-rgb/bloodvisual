package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;

public final class ArmorHudModule extends Module {
    public final BoolSetting horizontal = add(new BoolSetting("Horizontal", false));
    public final BoolSetting percent = add(new BoolSetting("Show percent", true));

    private static final EquipmentSlot[] SLOTS = {
        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public ArmorHudModule() {
        super("Armor HUD", "Armor pieces and their durability on screen.", Category.HUD, true);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        boolean hor = horizontal.get(), pct = percent.get();
        float cell = hor ? (pct ? 44f : 24f) : 22f;
        float w = hor ? cell * 4 + 8f : (pct ? 50f : 28f);
        float h = hor ? 28f : cell * 4 + 8f;
        float px = hor ? (mc.getWindow().getScaledWidth() - w) / 2f : mc.getWindow().getScaledWidth() - w - 8f;
        float py = hor ? mc.getWindow().getScaledHeight() - 78f : mc.getWindow().getScaledHeight() / 2f - h / 2f + 40f;

        bounds(px, py, w, h);
        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);

        for (int i = 0; i < 4; i++) {
            ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
            float ix = hor ? px + 6f + i * cell : px + 6f;
            float iy = hor ? py + 6f : py + 6f + i * cell;
            if (st.isEmpty()) {
                Render2D.rect(ctx, ix + 4f, iy + 4f, 8f, 8f, 4f, ColorUtil.alpha(0xFFFFFFFF, 0.08f * a), ColorUtil.alpha(0xFFFFFFFF, 0.08f * a));
                continue;
            }
            ctx.drawItem(st, (int) ix, (int) iy);
            ctx.drawStackOverlay(mc.textRenderer, st, (int) ix, (int) iy);
            if (pct && st.isDamageable()) {
                int max = st.getMaxDamage(), left = max - st.getDamage();
                int p = Math.round(100f * left / Math.max(1, max));
                int col = ColorUtil.lerp(0xFFE53935, 0xFF66BB6A, p / 100f);
                Render2D.text(ctx, p + "%", ix + 20f, iy + 4f, ColorUtil.alpha(col, a));
            }
        }
    }
}
