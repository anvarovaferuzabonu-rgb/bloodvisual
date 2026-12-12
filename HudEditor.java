package dev.blood.visual.gui;

import dev.blood.visual.config.ConfigManager;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Редактор интерфейса: пока открыт чат, HUD-элементы можно перетаскивать мышью.
 * ПКМ по элементу — вернуть на место. Положение сохраняется в конфиге.
 */
public final class HudEditor {
    /** true, пока открыт чат (модули могут показать «заглушку», даже если им нечего рисовать). */
    public static boolean active;

    private static Module dragging;
    private static float grabX, grabY;
    private static boolean leftWas, rightWas;

    private HudEditor() {}

    public static void update(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        active = mc.currentScreen instanceof ChatScreen;
        if (!active) {
            if (dragging != null) { dragging = null; save(); }
            leftWas = rightWas = false;
            return;
        }

        double sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        double mx = mc.mouse.getX() * sw / mc.getWindow().getWidth();
        double my = mc.mouse.getY() * sh / mc.getWindow().getHeight();
        long h = mc.getWindow().getHandle();
        boolean left = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean right = GLFW.glfwGetMouseButton(h, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;

        List<Module> all = ModuleManager.INSTANCE.modules;
        Module hover = null;
        for (int i = all.size() - 1; i >= 0; i--) {
            Module m = all.get(i);
            if (m.category != Category.HUD || !m.isEnabled() || !m.hasBounds()) continue;
            float x = m.rx + m.hudX, y = m.ry + m.hudY;
            if (mx >= x && mx <= x + m.rw && my >= y && my <= y + m.rh) { hover = m; break; }
        }

        if (left && !leftWas && hover != null) {
            dragging = hover;
            grabX = (float) mx - (hover.rx + hover.hudX);
            grabY = (float) my - (hover.ry + hover.hudY);
        }
        if (!left && dragging != null) { dragging = null; save(); }
        if (dragging != null) {
            float nx = (float) mx - grabX, ny = (float) my - grabY;
            nx = Math.max(0f, Math.min((float) sw - dragging.rw, nx));
            ny = Math.max(0f, Math.min((float) sh - dragging.rh, ny));
            dragging.hudX = nx - dragging.rx;
            dragging.hudY = ny - dragging.ry;
        }
        if (right && !rightWas && hover != null) { hover.hudX = 0f; hover.hudY = 0f; save(); }
        leftWas = left;
        rightWas = right;

        // рамки вокруг элементов
        for (Module m : all) {
            if (m.category != Category.HUD || !m.isEnabled() || !m.hasBounds()) continue;
            float x = m.rx + m.hudX, y = m.ry + m.hudY;
            boolean hot = m == hover || m == dragging;
            float a = hot ? 0.95f : 0.45f;
            Render2D.ring(ctx, x - 2f, y - 2f, m.rw + 4f, m.rh + 4f, 8f, -1.5f, 0f, a, a, Theme.accent(), Theme.accent2());
            if (hot) Render2D.text(ctx, m.name, x, y - 12f, ColorUtil.alpha(Theme.TEXT, 0.95f));
        }
        String hint = Lang.ru ? "Перетаскивай элементы мышью  |  ПКМ по элементу — вернуть на место"
                              : "Drag elements with the mouse  |  RMB on an element — reset";
        Render2D.text(ctx, hint, (float) (sw - Render2D.width(hint)) / 2f, 6f, ColorUtil.alpha(Theme.TEXT, 0.9f));
    }

    private static void save() {
        try { ConfigManager.save("default"); } catch (Throwable ignored) { }
    }
}
