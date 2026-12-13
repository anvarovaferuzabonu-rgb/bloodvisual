package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;

import java.util.Random;

/**
 * Свап нагрудник <-> элитры по бинду «как человек»: открывает инвентарь, кликает по слотам с паузами,
 * закрывает инвентарь. Привяжи клавишу в панели настроек модуля (ПКМ по карточке, строка «Бинд»).
 */
public final class ElytraSwapModule extends Module {
    public final NumberSetting delay = add(new NumberSetting("Delay (ticks)", 3, 1, 10, 1));
    public final BoolSetting open = add(new BoolSetting("Open inventory", true));
    public final BoolSetting close = add(new BoolSetting("Close after", true));

    private int step = -1, wait, src;
    private final Random rnd = new Random();

    public ElytraSwapModule() {
        super("Elytra Swap", "Swaps chestplate and elytra like a human (opens inventory).", Category.UTILITIES, true);
    }

    @Override public void onBind() { start(); }

    private void msg(String ru, String en) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player != null) mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? ru : en)), true);
    }

    private void start() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (step >= 0 || mc.player == null || mc.interactionManager == null || mc.currentScreen != null || !isEnabled()) return;
        boolean haveElytra = mc.player.getEquippedStack(EquipmentSlot.CHEST).isOf(Items.ELYTRA);
        src = -1;
        for (int i = 9; i <= 44; i++) {
            ItemStack st = mc.player.playerScreenHandler.getSlot(i).getStack();
            if (st.isEmpty()) continue;
            boolean ely = st.isOf(Items.ELYTRA);
            boolean chest = mc.player.getPreferredEquipmentSlot(st) == EquipmentSlot.CHEST;
            if (haveElytra ? (!ely && chest) : ely) { src = i; break; }
        }
        if (src < 0) {
            msg(haveElytra ? "В инвентаре нет нагрудника" : "В инвентаре нет элитр", haveElytra ? "No chestplate in inventory" : "No elytra in inventory");
            return;
        }
        step = 0;
        wait = 0;
    }

    private int pause() { return delay.i() + (rnd.nextInt(3) - 1 > 0 ? 1 : 0); }

    private void click(MinecraftClient mc, int slot) {
        mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slot, 0, SlotActionType.PICKUP, mc.player);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        if (step < 0 || mc.player == null || mc.interactionManager == null) { step = -1; return; }
        if (wait-- > 0) return;
        switch (step) {
            case 0 -> {
                if (open.get()) mc.setScreen(new InventoryScreen(mc.player));
                step = 1; wait = pause();
            }
            case 1 -> { click(mc, src); step = 2; wait = pause(); }
            case 2 -> { click(mc, 6); step = 3; wait = pause(); }        // слот 6 — нагрудник
            case 3 -> {
                if (!mc.player.playerScreenHandler.getCursorStack().isEmpty()) click(mc, src); // вернуть снятый предмет
                step = 4; wait = pause();
            }
            default -> {
                if (open.get() && close.get() && mc.currentScreen instanceof InventoryScreen) mc.currentScreen.close();
                step = -1;
            }
        }
    }
}
