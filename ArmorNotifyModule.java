package dev.blood.visual.module.impl;

import dev.blood.visual.gui.HudEditor;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Напоминает, когда прочность брони (и элитр) ниже порога: красная плашка, звук и сообщение в чат. */
public final class ArmorNotifyModule extends Module {
    public final NumberSetting threshold = add(new NumberSetting("Threshold (%)", 20, 5, 50, 1));
    public final NumberSetting repeat = add(new NumberSetting("Repeat (s)", 20, 5, 120, 5));
    public final BoolSetting alert = add(new BoolSetting("Screen alert", true));
    public final BoolSetting chat = add(new BoolSetting("Chat message", true));
    public final BoolSetting sound = add(new BoolSetting("Sound", true));

    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String[] RU = {"Шлем", "Нагрудник", "Поножи", "Ботинки"};
    private static final String[] EN = {"Helmet", "Chestplate", "Leggings", "Boots"};

    private final boolean[] low = new boolean[4];
    private int tick, lastNotify = -100000, showUntil = -1;
    private final List<String> lines = new ArrayList<>();

    public ArmorNotifyModule() {
        super("Armor Notify", "Warns when armor durability is low.", Category.HUD, true);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        tick++;
        if (tick % 10 != 0 || mc.player == null) return;
        List<String> now = new ArrayList<>();
        boolean fresh = false;
        for (int i = 0; i < 4; i++) {
            ItemStack st = mc.player.getEquippedStack(SLOTS[i]);
            boolean isLow = false;
            if (!st.isEmpty() && st.isDamageable() && st.getMaxDamage() > 0) {
                float pct = 100f * (st.getMaxDamage() - st.getDamage()) / st.getMaxDamage();
                if (pct < threshold.f()) {
                    isLow = true;
                    String name = i == 1 && st.isOf(Items.ELYTRA) ? (Lang.ru ? "Элитры" : "Elytra") : (Lang.ru ? RU[i] : EN[i]);
                    now.add(name + " " + String.format(Locale.ROOT, "%.0f%%", pct));
                }
            }
            if (isLow && !low[i]) fresh = true; // только что упало ниже порога
            low[i] = isLow;
        }
        lines.clear();
        lines.addAll(now);
        if (!now.isEmpty() && (fresh || tick - lastNotify >= repeat.i() * 20)) {
            lastNotify = tick;
            showUntil = tick + 100;
            if (chat.get()) mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? "Прочность брони низкая: §c" : "Low armor durability: §c") + String.join(", ", now)), false);
            if (sound.get()) {
                SoundEvent ev = SoundEvent.of(Identifier.ofVanilla("block.note_block.pling"));
                mc.getSoundManager().play(PositionedSoundInstance.master(ev, 0.55f, 1.0f));
            }
        }
    }

    @Override
    public void onHud(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        boolean show = alert.get() && showUntil > tick && !lines.isEmpty();
        if (!show && !HudEditor.active) return;
        List<String> rows = show ? lines : List.of(Lang.ru ? "Нагрудник 15%" : "Chestplate 15%");
        String title = Lang.ru ? "Броня на исходе!" : "Armor is low!";
        float w = Render2D.width(title) + 30f;
        for (String r : rows) w = Math.max(w, Render2D.width(r) + 30f);
        float h = 24f + rows.size() * 12f;
        float px = (mc.getWindow().getScaledWidth() - w) / 2f, py = 64f;
        bounds(px, py, w, h);
        float pulse = 0.65f + 0.35f * (float) Math.sin(System.currentTimeMillis() / 160.0);
        float a = show ? Math.min(1f, (showUntil - tick) / 15f) : 0.8f;
        Render2D.glow(ctx, px, py, w, h, 9f, 14f, 0.45f * pulse * a, 0xFFFF2D3F, 0xFFB3122B);
        Render2D.rect(ctx, px, py, w, h, 9f, ColorUtil.alpha(0xFF2A0A10, 0.88f * a), ColorUtil.alpha(0xFF160508, 0.9f * a));
        Render2D.ring(ctx, px, py, w, h, 9f, -1f, 0f, 0.9f * pulse * a, 0.9f * pulse * a, 0xFFFF4D5E, 0xFFFF4D5E);
        Render2D.text(ctx, "! " + title, px + 12f, py + 8f, ColorUtil.alpha(0xFFFF6B7A, a));
        for (int i = 0; i < rows.size(); i++) Render2D.text(ctx, rows.get(i), px + 14f, py + 22f + i * 12f, ColorUtil.alpha(0xFFFFFFFF, a));
    }
}
