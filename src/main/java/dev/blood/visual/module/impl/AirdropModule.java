package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.TextSetting;
import dev.blood.visual.social.GpsManager;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ловит в чате сообщение об аирдропе и ставит GPS-метку «Airdrop» на координаты из сообщения.
 * Формат сообщений зависит от сервера — слова-триггеры настраиваются в панели справа.
 */
public final class AirdropModule extends Module {
    public final TextSetting keywords = add(new TextSetting("Keywords", "airdrop, air drop, аирдроп, аир дроп, эйрдроп"));
    public final BoolSetting notify = add(new BoolSetting("Notify", true));
    public final BoolSetting sound = add(new BoolSetting("Sound", true));
    public final NumberSetting expire = add(new NumberSetting("Expire (min)", 0, 0, 60, 1));

    private static final String N = "(-?\\d{1,8})";
    private static final Pattern XYZ_LABEL = Pattern.compile("x\\s*[:=]?\\s*" + N + "[^\\d-]+y\\s*[:=]?\\s*" + N + "[^\\d-]+z\\s*[:=]?\\s*" + N, Pattern.CASE_INSENSITIVE);
    private static final Pattern XZ_LABEL = Pattern.compile("x\\s*[:=]?\\s*" + N + "[^\\d-]+z\\s*[:=]?\\s*" + N, Pattern.CASE_INSENSITIVE);
    private static final Pattern XYZ = Pattern.compile(N + "[,\\s]+" + N + "[,\\s]+" + N);
    private static final Pattern XZ = Pattern.compile(N + "[,\\s]+" + N);

    private long expireAtTick = -1;
    private int tick;

    public AirdropModule() {
        super("Airdrop GPS", "Marks airdrops from chat messages on the GPS.", Category.UTILITIES, true);
    }

    @Override
    public void onTick(MinecraftClient mc) {
        tick++;
        if (expireAtTick > 0 && tick >= expireAtTick) {
            GpsManager.remove("Airdrop");
            expireAtTick = -1;
        }
    }

    /** Вызывается для каждого входящего сообщения чата/системы. */
    public void onChat(String text) {
        if (!isEnabled() || text == null) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.world == null) return;
        String low = text.toLowerCase(Locale.ROOT);
        boolean hit = false;
        for (String k : keywords.get().split("[,;]")) if (!k.trim().isEmpty() && low.contains(k.trim().toLowerCase(Locale.ROOT))) { hit = true; break; }
        if (!hit) return;

        int[] c = parse(text);
        if (c == null) {
            if (notify.get()) mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru
                ? "Аирдроп: в сообщении нет координат. Поставь метку вручную: .gps add x z Airdrop"
                : "Airdrop: no coordinates in the message. Add it manually: .gps add x z Airdrop")), false);
            return;
        }
        int y = c[1] == Integer.MIN_VALUE ? mc.player.getBlockY() : c[1];
        GpsManager.add(new GpsManager.Point("Airdrop", c[0], y, c[2], GpsManager.currentDim()));
        if (expire.i() > 0) expireAtTick = tick + expire.i() * 60L * 20L;
        if (notify.get()) mc.player.sendMessage(Text.literal("§c[Blood Visual] §f" + (Lang.ru ? "Аирдроп отмечен: §a" : "Airdrop marked: §a") + c[0] + " " + y + " " + c[2]), false);
        if (sound.get()) {
            SoundEvent ev = SoundEvent.of(Identifier.ofVanilla("block.bell.use"));
            mc.getSoundManager().play(PositionedSoundInstance.master(ev, 1.2f, 1.0f));
        }
    }

    /** Возвращает {x, y|MIN_VALUE, z} или null. */
    private static int[] parse(String s) {
        Matcher m = XYZ_LABEL.matcher(s);
        if (m.find()) return new int[]{Integer.parseInt(m.group(1)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))};
        m = XZ_LABEL.matcher(s);
        if (m.find()) return new int[]{Integer.parseInt(m.group(1)), Integer.MIN_VALUE, Integer.parseInt(m.group(2))};
        m = XYZ.matcher(s);
        if (m.find()) {
            int x = Integer.parseInt(m.group(1)), y = Integer.parseInt(m.group(2)), z = Integer.parseInt(m.group(3));
            if (y >= -64 && y <= 400) return new int[]{x, y, z};
        }
        m = XZ.matcher(s);
        if (m.find()) return new int[]{Integer.parseInt(m.group(1)), Integer.MIN_VALUE, Integer.parseInt(m.group(2))};
        return null;
    }
}
