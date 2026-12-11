package dev.blood.visual.module;

import dev.blood.visual.module.impl.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final ModuleManager INSTANCE = new ModuleManager();

    public final List<Module> modules = new ArrayList<>();

    private ModuleManager() {
        modules.add(new AmbienceModule());       // первым: тон экрана рисуется под остальным HUD
        modules.add(new WatermarkModule());
        modules.add(new TargetHudModule());
        modules.add(new ArmorHudModule());
        modules.add(new InventoryHudModule());
        modules.add(new CoordinatesModule());
        modules.add(new BetterHeartModule());
        modules.add(new ChinaHatModule());
        modules.add(new CosmeticsModule());
        modules.add(new SwingAnimationModule());
        modules.add(new AnimationsModule());
        modules.add(new CustomHandModule());
        modules.add(new HitParticlesModule());
        modules.add(new JumpCirclesModule());
        modules.add(new ItemPhysicsModule());
        modules.add(new FullBrightModule());
        modules.add(new CustomFovModule());
        modules.add(new AspectRatioModule());
        modules.add(new NoBadEffectsModule());
        modules.add(new AutoSprintModule());
        modules.add(new AutoCommandModule());
        modules.add(new CustomSoundsModule());
        modules.add(new MainMenuModule());
    }

    public <T extends Module> T get(Class<T> type) {
        for (Module m : modules) if (type.isInstance(m)) return type.cast(m);
        throw new IllegalStateException("Module not registered: " + type.getName());
    }

    public List<Module> in(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.category == c) out.add(m);
        return out;
    }

    public void tick(MinecraftClient mc) {
        for (Module m : modules) if (m.isEnabled()) m.onTick(mc);
    }

    public void frameStart(MinecraftClient mc) {
        for (Module m : modules) if (m.isEnabled()) m.onFrameStart(mc);
    }

    public void renderHud(DrawContext ctx) {
        for (Module m : modules) if (m.isEnabled()) m.onHud(ctx);
    }

    public void renderWorld(WorldRenderContext ctx) {
        if (MinecraftClient.getInstance().player == null) return;
        for (Module m : modules) if (m.isEnabled()) m.onWorld(ctx);
    }

    public void onAttack(Entity e) {
        for (Module m : modules) if (m.isEnabled()) m.onAttack(e);
    }

    /** Вызывается при закрытии игры: вернуть настройки, которые мы меняли (gamma). */
    public void shutdown() {
        get(FullBrightModule.class).restore();
    }
}
