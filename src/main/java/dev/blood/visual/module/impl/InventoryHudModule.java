package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

public final class InventoryHudModule extends Module {
    public final BoolSetting hotbar = add(new BoolSetting("Show hotbar", false));

    public InventoryHudModule() {
        super("Inventory HUD", "Shows your inventory on screen.", Category.HUD, false);
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        float a = fade.update();
        int rows = hotbar.get() ? 4 : 3;
        float w = 9 * 18 + 16f, h = rows * 18 + 16f;
        float px = mc.getWindow().getScaledWidth() - w - 8f, py = 8f;
        bounds(px, py, w, h);

        Render2D.glow(ctx, px, py, w, h, 8f, 10f, 0.18f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, w, h, 8f, ColorUtil.alpha(0xFF1B1B22, 0.74f * a), ColorUtil.alpha(0xFF101015, 0.82f * a));
        Render2D.border(ctx, px, py, w, h, 8f, 0.5f * a);

        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < 9; c++) {
                int slot = (hotbar.get() && r == 3) ? c : 9 + r * 9 + c;
                ItemStack st = mc.player.getInventory().getStack(slot);
                float ix = px + 8f + c * 18f + 1f, iy = py + 8f + r * 18f + 1f;
                if (st.isEmpty()) continue;
                ctx.drawItem(st, (int) ix, (int) iy);
                ctx.drawStackOverlay(mc.textRenderer, st, (int) ix, (int) iy);
            }
        }
    }
}
