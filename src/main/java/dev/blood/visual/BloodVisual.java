package dev.blood.visual;

import dev.blood.visual.gui.ClickGuiScreen;
import dev.blood.visual.gui.EmoteScreen;
import dev.blood.visual.module.ModuleManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.ActionResult;
import org.lwjgl.glfw.GLFW;

public class BloodVisual implements ClientModInitializer {
    public static final String MOD_ID = "bloodvisual";
    public static KeyBinding openGui;
    public static KeyBinding emoteKey;

    @Override
    public void onInitializeClient() {
        ModuleManager mm = ModuleManager.INSTANCE;

        openGui = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.bloodvisual.gui", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "key.categories.bloodvisual"));
        emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.bloodvisual.emotes", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "key.categories.bloodvisual"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openGui.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new ClickGuiScreen(openGui));
                }
            }
            while (emoteKey.wasPressed()) {
                if (client.currentScreen == null && client.player != null) {
                    client.setScreen(new EmoteScreen());
                }
            }
            if (client.player != null && client.world != null) mm.tick(client);
        });

        HudRenderCallback.EVENT.register((ctx, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            mm.renderHud(ctx);
        });

        WorldRenderEvents.START.register(ctx -> mm.frameStart(MinecraftClient.getInstance()));
        WorldRenderEvents.AFTER_TRANSLUCENT.register(mm::renderWorld);

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient && player == MinecraftClient.getInstance().player) mm.onAttack(entity);
            return ActionResult.PASS;
        });

        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> mm.shutdown());
    }
}
