package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;

/** Бросок эндер-жемчуга по бинду: берёт жемчуг из хотбара, кидает и возвращает прежний слот. */
public final class ClickPearlModule extends Module {
    public final BoolSetting switchBack = add(new BoolSetting("Switch back", true));

    private int back = -1;

    public ClickPearlModule() {
        super("Click Pearl", "Throws an ender pearl from the hotbar with one key.", Category.UTILITIES, true);
    }

    @Override
    public void onBind() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (!isEnabled() || mc.player == null || mc.interactionManager == null || mc.currentScreen != null || back >= 0) return;
        int slot = -1;
        for (int i = 0; i < 9; i++) if (mc.player.getInventory().getStack(i).isOf(Items.ENDER_PEARL)) { slot = i; break; }
        if (slot < 0) {
            mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? "Нет жемчуга в хотбаре" : "No ender pearl in hotbar")), true);
            return;
        }
        int prev = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().setSelectedSlot(slot);
        ActionResult r = mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        if (r.isAccepted()) mc.player.swingHand(Hand.MAIN_HAND);
        back = switchBack.get() ? prev : -1;
        if (back == slot) back = -1;
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (back >= 0 && mc.player != null) {
            mc.player.getInventory().setSelectedSlot(back);
            back = -1;
        }
    }
}
