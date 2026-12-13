package dev.blood.visual;

import dev.blood.visual.config.ConfigManager;
import dev.blood.visual.emote.EmoteManager;
import dev.blood.visual.gui.BloodTitleScreen;
import dev.blood.visual.gui.ClickGuiScreen;
import dev.blood.visual.gui.EmoteScreen;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.AirdropModule;
import dev.blood.visual.module.impl.AnimationsModule;
import dev.blood.visual.module.impl.AspectRatioModule;
import dev.blood.visual.module.impl.FriendsModule;
import dev.blood.visual.module.impl.GpsModule;
import dev.blood.visual.module.impl.MainMenuModule;
import dev.blood.visual.social.ChatCommands;
import dev.blood.visual.social.FriendManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class BloodVisual implements ClientModInitializer {
    public static final String MOD_ID = "bloodvisual";
    public static KeyBinding openGui;
    public static KeyBinding emoteKey;
    private static boolean configLoaded;

    @Override
    public void onInitializeClient() {
        ModuleManager mm = ModuleManager.INSTANCE;

        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.bloodvisual.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.bloodvisual"));
        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.bloodvisual.emotes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.bloodvisual"));

        ClientTickEvents.START_CLIENT_TICK.register(client -> {
            if (!configLoaded) { // конфиг "default" подхватываем на первом тике, когда игра уже готова
                configLoaded = true;
                try { ConfigManager.load("default"); } catch (Throwable ignored) { }
                try { dev.blood.visual.alt.AltManager.ensure(); if (dev.blood.visual.alt.AltManager.autoApply && !dev.blood.visual.alt.AltManager.last.isEmpty()) dev.blood.visual.alt.AltManager.apply(dev.blood.visual.alt.AltManager.last); } catch (Throwable ignored) { }
            }
            if (client.currentScreen != null && client.currentScreen.getClass() == TitleScreen.class
                && mm.get(MainMenuModule.class).isEnabled()) {
                client.setScreen(new BloodTitleScreen());
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new ClickGuiScreen(openGui, null));
                }
            }
            while (emoteKey.wasPressed()) {
                if (client.player == null || !mm.get(AnimationsModule.class).isEnabled()) continue;
                if (EmoteManager.isActive()) EmoteManager.stop();
                else if (client.currentScreen == null) client.setScreen(new EmoteScreen());
            }
            if (client.currentScreen == null && client.player != null) { try { mm.pollBinds(client); } catch (Throwable ignored) { } }
            if (client.player != null && client.world != null) mm.tick(client);
            else if (EmoteManager.isActive()) EmoteManager.stop();
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            mm.renderHud(ctx);
        });

        WorldRenderEvents.START.register(ctx -> {
            mm.frameStart(MinecraftClient.getInstance());
            try { mm.get(AspectRatioModule.class).apply(ctx.projectionMatrix()); } catch (Throwable ignored) { }
        });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(mm::renderWorld);

        // атака: друзей бить нельзя, остальным — эффекты/звуки
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player) {
                FriendsModule fm = mm.get(FriendsModule.class);
                if (fm.isEnabled() && fm.protect.get() && FriendManager.isFriendEntity(entity)) {
                    fm.warn();
                    return ActionResult.FAIL;
                }
                mm.onAttack(entity);
            }
            return ActionResult.PASS;
        });

        // чат: команды с точкой (.gps, .friend, .cfg) и слово-триггер GPS («көрді»)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            try {
                if (ChatCommands.handle(message)) return false;
                if (mm.get(GpsModule.class).tryTrigger(message)) return false;
            } catch (Throwable ignored) { }
            return true;
        });

        // входящие сообщения: аирдроп -> GPS-метка
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            try { if (!overlay) mm.get(AirdropModule.class).onChat(message.getString()); } catch (Throwable ignored) { }
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, time) -> {
            try { mm.get(AirdropModule.class).onChat(message.getString()); } catch (Throwable ignored) { }
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            try { ConfigManager.save("default"); } catch (Throwable ignored) { }
            mm.shutdown();
        });
    }
}
