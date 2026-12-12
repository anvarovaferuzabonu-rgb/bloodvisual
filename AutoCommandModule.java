package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.TextSetting;
import net.minecraft.client.MinecraftClient;

/** Отправляет команду/сообщение при входе в мир или по таймеру. Команда пишется в панели настроек. */
public final class AutoCommandModule extends Module {
    public final TextSetting command = add(new TextSetting("Command", "/home"));
    public final ModeSetting trigger = add(new ModeSetting("Trigger", "On join", "Interval"));
    public final NumberSetting delay = add(new NumberSetting("Delay (s)", 3, 1, 30, 1));
    public final NumberSetting interval = add(new NumberSetting("Interval (s)", 60, 5, 600, 5));

    private Object lastWorld;
    private int ticks;
    private boolean sentOnJoin;

    public AutoCommandModule() {
        super("Auto Command", "Sends a command on join or on a timer.", Category.UTILITIES, false);
    }

    @Override
    public void onEnable() { lastWorld = null; ticks = 0; sentOnJoin = false; }

    @Override
    public void onTick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null) return;
        if (mc.world != lastWorld) { lastWorld = mc.world; ticks = 0; sentOnJoin = false; }
        ticks++;
        if (trigger.index() == 0) {
            if (!sentOnJoin && ticks >= delay.i() * 20) { send(mc); sentOnJoin = true; }
        } else if (ticks >= interval.i() * 20) {
            ticks = 0;
            send(mc);
        }
    }

    private void send(MinecraftClient mc) {
        String c = command.get().trim();
        if (c.isEmpty() || mc.player == null) return;
        if (c.startsWith("/")) mc.player.networkHandler.sendChatCommand(c.substring(1));
        else mc.player.networkHandler.sendChatMessage(c);
    }
}
