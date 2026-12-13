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
import java.util.Locale;

/**
 * Редактор интерфейса: пока открыт чат, HUD-элементы можно перетаскивать мышью.
 * ПКМ по элементу — окно настройки размера (слайдер) и кнопка «Сбросить».
 */
public final class HudEditor {
    /** true, пока открыт чат (модули могут показать «заглушку», даже если им нечего рисовать). */
    public static boolean active;

    private static final float PW = 160f, PH = 66f;
    private static Module dragging, popup;
    private static boolean sliderDrag;
    private static float grabX, grabY, popX, popY;
    private static boolean leftWas, rightWas;

    private HudEditor() {}

    public static void update(DrawContext ctx) {
        MinecraftClient mc = MinecraftClient.getInstance();
        active = mc.currentScreen instanceof ChatScreen;
        if (!active) {
            if (dragging != null || sliderDrag) save();
            dragging = null; popup = null; sliderDrag = false;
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
            if (mx >= x && mx <= x + m.rw * m.hudScale && my >= y && my <= y + m.rh * m.hudScale) { hover = m; break; }
        }

        boolean inPopup = popup != null && mx >= popX && mx <= popX + PW && my >= popY && my <= popY + PH;
        float sx = popX + 12f, sWidth = PW - 24f, sy = popY + 34f;

        if (left && !leftWas) {
            if (inPopup) {
                if (my >= sy - 8f && my <= sy + 12f && mx >= sx - 4f && mx <= sx + sWidth + 4f) sliderDrag = true;
                else if (my >= popY + PH - 24f && my <= popY + PH - 6f) {
                    popup.hudX = 0f; popup.hudY = 0f; popup.hudScale = 1f; save();
                }
            } else {
                popup = null;
                if (hover != null) {
                    dragging = hover;
                    grabX = (float) mx - (hover.rx + hover.hudX);
                    grabY = (float) my - (hover.ry + hover.hudY);
                }
            }
        }
        if (!left) {
            if (dragging != null) { dragging = null; save(); }
            if (sliderDrag) { sliderDrag = false; save(); }
        }
        if (sliderDrag && popup != null) {
            float t = (float) Math.max(0.0, Math.min(1.0, (mx - sx) / sWidth));
            popup.hudScale = Math.round((0.5f + 1.5f * t) * 20f) / 20f;
        }
        if (dragging != null) {
            float ww = dragging.rw * dragging.hudScale, hh = dragging.rh * dragging.hudScale;
            float nx = Math.max(0f, Math.min((float) sw - ww, (float) mx - grabX));
            float ny = Math.max(0f, Math.min((float) sh - hh, (float) my - grabY));
            dragging.hudX = nx - dragging.rx;
            dragging.hudY = ny - dragging.ry;
        }
        if (right && !rightWas && hover != null) {
            popup = hover;
            float x = hover.rx + hover.hudX, y = hover.ry + hover.hudY + hover.rh * hover.hudScale + 6f;
            popX = Math.max(4f, Math.min((float) sw - PW - 4f, x));
            popY = Math.max(16f, Math.min((float) sh - PH - 30f, y));
            sliderDrag = false;
        }
        leftWas = left;
        rightWas = right;

        // рамки вокруг элементов
        for (Module m : all) {
            if (m.category != Category.HUD || !m.isEnabled() || !m.hasBounds()) continue;
            float x = m.rx + m.hudX, y = m.ry + m.hudY, w = m.rw * m.hudScale, hh = m.rh * m.hudScale;
            boolean hot = m == hover || m == dragging || m == popup;
            float a = hot ? 0.95f : 0.45f;
            Render2D.ring(ctx, x - 2f, y - 2f, w + 4f, hh + 4f, 8f, -1.5f, 0f, a, a, Theme.accent(), Theme.accent2());
            if (hot) Render2D.text(ctx, m.name, x, y - 12f, ColorUtil.alpha(Theme.TEXT, 0.95f));
        }

        // окно размера
        if (popup != null) {
            Render2D.glow(ctx, popX, popY, PW, PH, 10f, 12f, 0.3f, Theme.accent(), Theme.accent2());
            Render2D.rect(ctx, popX, popY, PW, PH, 10f, ColorUtil.alpha(0xFF232328, 0.97f), ColorUtil.alpha(0xFF161619, 0.97f));
            Render2D.border(ctx, popX, popY, PW, PH, 10f, 0.6f);
            Render2D.text(ctx, popup.name, popX + 12f, popY + 9f, ColorUtil.alpha(Theme.TEXT, 1f));
            String val = String.format(Locale.ROOT, "%.2fx", popup.hudScale);
            Render2D.text(ctx, Lang.ru ? "Размер" : "Size", popX + 12f, popY + 21f, ColorUtil.alpha(Theme.SUB, 1f));
            Render2D.text(ctx, val, popX + PW - 12f - Render2D.width(val), popY + 21f, ColorUtil.alpha(Theme.TEXT, 1f));
            float t = (popup.hudScale - 0.5f) / 1.5f;
            Render2D.rect(ctx, sx, sy, sWidth, 3f, 1.5f, ColorUtil.alpha(0xFFFFFFFF, 0.16f), ColorUtil.alpha(0xFFFFFFFF, 0.16f));
            Render2D.rect(ctx, sx, sy, Math.max(3f, sWidth * t), 3f, 1.5f, Theme.accent(), ColorUtil.lerp(Theme.accent(), Theme.accent2(), t));
            Render2D.rect(ctx, sx + sWidth * t - 4f, sy - 2.5f, 8f, 8f, 4f, 0xFFFFFFFF, 0xFFFFFFFF);
            float by = popY + PH - 24f;
            boolean over = mx >= popX + 12f && mx <= popX + PW - 12f && my >= by && my <= by + 18f;
            int bc = ColorUtil.alpha(0xFFFFFFFF, over ? 0.18f : 0.09f);
            Render2D.rect(ctx, popX + 12f, by, PW - 24f, 18f, 9f, bc, bc);
            String rb = Lang.ru ? "Сбросить позицию и размер" : "Reset position and size";
            Render2D.text(ctx, rb, popX + (PW - Render2D.width(rb)) / 2f, by + 5f, ColorUtil.alpha(Theme.TEXT, 1f));
        }

        String hint = Lang.ru ? "Перетаскивай элементы мышью  |  ПКМ по элементу — размер"
                              : "Drag elements with the mouse  |  RMB on an element — size";
        Render2D.text(ctx, hint, (float) (sw - Render2D.width(hint)) / 2f, 6f, ColorUtil.alpha(Theme.TEXT, 0.9f));
    }

    private static void save() {
        try { ConfigManager.save("default"); } catch (Throwable ignored) { }
    }
}
