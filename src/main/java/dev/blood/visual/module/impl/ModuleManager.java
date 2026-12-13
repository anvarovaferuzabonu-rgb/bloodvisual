package dev.blood.visual.module;

import dev.blood.visual.gui.HudEditor;
import dev.blood.visual.module.impl.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    public static final ModuleManager INSTANCE = new ModuleManager();
    private static final Logger LOG = LoggerFactory.getLogger("BloodVisual");

    public final List<Module> modules = new ArrayList<>();

    private ModuleManager() {
        modules.add(new AmbienceModule());       // первым: тон экрана рисуется под остальным HUD
        modules.add(new WatermarkModule());
        modules.add(new TargetHudModule());
        modules.add(new CoordinatesModule());
        modules.add(new ArmorHudModule());
        modules.add(new InventoryHudModule());
        modules.add(new BetterNearModule());
        modules.add(new ChinaHatModule());
        modules.add(new SwingAnimationModule());
        modules.add(new HitParticlesModule());
        modules.add(new JumpCirclesModule());
        modules.add(new CustomHandModule());
        modules.add(new CosmeticsModule());
        modules.add(new ItemPhysicsModule());
        modules.add(new AnimationsModule());
        modules.add(new FullBrightModule());
        modules.add(new CustomFovModule());
        modules.add(new AspectRatioModule());
        modules.add(new NoBadEffectsModule());
        modules.add(new AutoSprintModule());
        modules.add(new FastExpModule());
        modules.add(new AutoCommandModule());
        modules.add(new CustomSoundsModule());
        modules.add(new ArmorNotifyModule());
        modules.add(new EffectsHudModule());
        modules.add(new FriendListModule());
        modules.add(new ElytraSwapModule());
        modules.add(new ClickPearlModule());
        modules.add(new KillEffectModule());
        modules.add(new GpsModule());
        modules.add(new FriendsModule());
        modules.add(new AirdropModule());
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

    /** Если модуль выбросил исключение — выключаем его, а игру не роняем. */
    private void fail(Module m, Throwable t) {
        LOG.error("Module '{}' failed and was disabled", m.name, t);
        try { m.setEnabled(false); } catch (Throwable ignored) { }
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.player != null) mc.player.sendMessage(Text.literal("[Blood Visual] " + m.name + " отключён из-за ошибки (см. latest.log)"), false);
        } catch (Throwable ignored) { }
    }

    public void tick(MinecraftClient mc) {
        for (Module m : modules) if (m.isEnabled()) { try { m.onTick(mc); } catch (Throwable t) { fail(m, t); } }
    }

    public void frameStart(MinecraftClient mc) {
        for (Module m : modules) if (m.isEnabled()) { try { m.onFrameStart(mc); } catch (Throwable t) { fail(m, t); } }
    }

    public void renderHud(DrawContext ctx) {
        for (Module m : modules) {
            if (!m.isEnabled()) continue;
            boolean hud = m.category == Category.HUD;
            if (hud) {
                ctx.getMatrices().push();
                ctx.getMatrices().translate(m.hudX + m.rx, m.hudY + m.ry, 0f);
                ctx.getMatrices().scale(m.hudScale, m.hudScale, 1f);
                ctx.getMatrices().translate(-m.rx, -m.ry, 0f);
            }
            try { m.onHud(ctx); } catch (Throwable t) { fail(m, t); }
            finally { if (hud) ctx.getMatrices().pop(); }
        }
        try { HudEditor.update(ctx); } catch (Throwable ignored) { }
    }

    public void renderWorld(WorldRenderContext ctx) {
        if (MinecraftClient.getInstance().player == null) return;
        for (Module m : modules) if (m.isEnabled()) { try { m.onWorld(ctx); } catch (Throwable t) { fail(m, t); } }
    }

    /** Опрос биндов: вызывается каждый тик, когда не открыт никакой экран. */
    public void pollBinds(MinecraftClient mc) {
        long win = mc.getWindow().getHandle();
        for (Module m : modules) {
            if (m.bind <= 0) { m.bindWas = false; continue; }
            boolean down = net.minecraft.client.util.InputUtil.isKeyPressed(win, m.bind);
            if (down && !m.bindWas) { try { m.onBind(); } catch (Throwable t) { fail(m, t); } }
            m.bindWas = down;
        }
    }

    public void onAttack(Entity e) {
        for (Module m : modules) if (m.isEnabled()) { try { m.onAttack(e); } catch (Throwable t) { fail(m, t); } }
    }

    /** При закрытии игры возвращаем настройки, которые меняли (gamma, FOV). */
    public void shutdown() {
        try { get(FullBrightModule.class).restore(); } catch (Throwable ignored) { }
        try { get(CustomFovModule.class).restore(); } catch (Throwable ignored) { }
    }
}
