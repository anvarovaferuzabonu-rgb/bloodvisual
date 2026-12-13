package dev.blood.visual.module;

import dev.blood.visual.module.setting.Setting;
import dev.blood.visual.util.Anim;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.Entity;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    public final String name, description;
    public final Category category;
    public final List<Setting<?>> settings = new ArrayList<>();
    /** Плавное появление при включении (используют HUD/мировые модули). */
    public final Anim.Smooth fade = new Anim.Smooth(0f, 10f);
    /** Положение тумблера в ClickGUI. */
    public final Anim.Smooth guiSwitch = new Anim.Smooth(0f, 14f);

    /** Смещение HUD-элемента, заданное пользователем (перетаскивание в открытом чате). */
    public float hudX, hudY;
    /** Размер HUD-элемента (меняется правой кнопкой по элементу при открытом чате). */
    public float hudScale = 1f;
    /** Клавиша-бинд (GLFW key code) или -1. */
    public int bind = -1;
    public boolean bindWas;
    /** Последние границы HUD-элемента (до смещения) — нужны редактору интерфейса. */
    public float rx, ry, rw, rh;

    private boolean enabled;

    protected Module(String name, String description, Category category, boolean enabled) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabled;
        float v = enabled ? 1f : 0f;
        fade.value = fade.target = v;
        guiSwitch.value = guiSwitch.target = v;
    }

    protected <S extends Setting<?>> S add(S s) {
        settings.add(s);
        return s;
    }

    /** HUD-модули вызывают это при отрисовке, чтобы элемент можно было перетаскивать. */
    protected void bounds(float x, float y, float w, float h) {
        rx = x; ry = y; rw = w; rh = h;
    }

    public boolean hasBounds() { return rw > 0f && rh > 0f; }

    public boolean isEnabled() { return enabled; }

    public void setEnabled(boolean v) {
        if (enabled == v) return;
        enabled = v;
        guiSwitch.target = v ? 1f : 0f;
        if (v) {
            fade.value = 0f;
            fade.target = 1f;
            onEnable();
        } else {
            onDisable();
        }
    }

    public void toggle() { setEnabled(!enabled); }

    /** Нажат бинд: по умолчанию переключает модуль; действия (Elytra Swap, Click Pearl) переопределяют. */
    public void onBind() { toggle(); }

    public void onEnable() {}
    public void onDisable() {}
    public void onTick(MinecraftClient mc) {}
    public void onHud(DrawContext ctx) {}
    public void onWorld(WorldRenderContext ctx) {}
    public void onFrameStart(MinecraftClient mc) {}
    public void onAttack(Entity target) {}
}
