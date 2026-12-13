package dev.blood.visual.gui;

import dev.blood.visual.alt.AltManager;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Alt Manager: смена ника (офлайн-аккаунты). Открывается из главного меню. */
public final class AltManagerScreen extends Screen {
    private record Btn(float x, float y, float w, float h, Runnable action) {}

    private final Screen parent;
    private final Anim.Smooth intro = new Anim.Smooth(0f, 6f);
    private final List<Btn> btns = new ArrayList<>();
    private String input = "";
    private boolean focused;
    private String status = "";
    private long statusUntil;
    private float scroll;
    private double mx, my;

    public AltManagerScreen(Screen parent) {
        super(Text.literal("Alt Manager"));
        this.parent = parent;
        AltManager.ensure();
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }

    private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 3500; }

    private void button(DrawContext ctx, float x, float y, float w, float h, String label, float a, boolean accent, Runnable action) {
        boolean over = mx >= x && mx <= x + w && my >= y && my <= y + h;
        int c1 = accent ? ColorUtil.alpha(Theme.accent(), over ? 0.9f : 0.6f) : ColorUtil.alpha(0xFFFFFFFF, over ? 0.16f : 0.09f);
        int c2 = accent ? ColorUtil.alpha(Theme.accent2(), over ? 0.9f : 0.6f) : c1;
        Render2D.rect(ctx, x, y, w, h, h / 2f, ColorUtil.alpha(c1, a), ColorUtil.alpha(c2, a));
        Render2D.text(ctx, label, x + (w - Render2D.width(label)) / 2f, y + (h - 8f) / 2f, ColorUtil.alpha(0xFFFFFFFF, a));
        btns.add(new Btn(x, y, w, h, action));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        mx = mouseX; my = mouseY;
        intro.target = 1f;
        float a = MathHelper.clamp(intro.update(), 0f, 1f);
        btns.clear();
        float w = width, h = height;

        int top = 0xFF1A0306, bot = 0xFF5A0912;
        Render2D.quad4(ctx, 0, 0, w, h, top, top, bot, bot);
        Render2D.radial(ctx, w * 0.5f, h * 0.3f, h * 0.85f, 0xFFD3162B, 0.35f);
        float e = Math.min(w, h) * 0.38f;
        int edge = ColorUtil.alpha(0xFF000000, 0.6f), none = ColorUtil.alpha(0xFF000000, 0f);
        Render2D.quad4(ctx, 0, 0, w, e, edge, edge, none, none);
        Render2D.quad4(ctx, 0, h - e, w, e, none, none, edge, edge);

        float pw = 360f, ph = Math.min(270f, h - 30f);
        float px = (w - pw) / 2f, py = (h - ph) / 2f + (1f - Anim.easeOutCubic(a)) * 14f;
        Render2D.glow(ctx, px, py, pw, ph, 14f, 22f, 0.28f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, pw, ph, 14f, ColorUtil.alpha(0xFF1C0A0E, 0.93f * a), ColorUtil.alpha(0xFF100508, 0.95f * a));
        Render2D.border(ctx, px, py, pw, ph, 14f, 0.45f * a);

        Render2D.drop(ctx, px + 24f, py + 22f, 7f, a);
        Render2D.gradientText(ctx, "Alt Manager", px + 42f, py + 18f, a);
        String cur = (Lang.ru ? "Сейчас: " : "Current: ") + AltManager.current();
        Render2D.text(ctx, cur, px + pw - 16f - Render2D.width(cur), py + 18f, ColorUtil.alpha(0xFFFFB4BC, a));

        // ввод ника
        float iy = py + 42f;
        float bw = 86f;
        Render2D.rect(ctx, px + 16f, iy, pw - 32f - bw - 6f, 20f, 7f, ColorUtil.alpha(0xFF0F0508, 0.9f * a), ColorUtil.alpha(0xFF0F0508, 0.9f * a));
        if (focused) Render2D.border(ctx, px + 16f, iy, pw - 32f - bw - 6f, 20f, 7f, 0.9f * a);
        else Render2D.ring(ctx, px + 16f, iy, pw - 32f - bw - 6f, 20f, 7f, -1f, 0f, 0.12f * a, 0.12f * a, 0xFFFFFFFF, 0xFFFFFFFF);
        String show = input;
        boolean caret = focused && (System.currentTimeMillis() / 500) % 2 == 0;
        if (input.isEmpty() && !focused) Render2D.text(ctx, Lang.ru ? "Новый ник (3-16: A-Z, 0-9, _)" : "New name (3-16: A-Z, 0-9, _)", px + 24f, iy + 6f, ColorUtil.alpha(0xFF8E8EA0, 0.7f * a));
        else Render2D.text(ctx, show + (caret ? "|" : ""), px + 24f, iy + 6f, ColorUtil.alpha(0xFFFFFFFF, a));
        btns.add(new Btn(px + 16f, iy, pw - 32f - bw - 6f, 20f, () -> focused = true));
        button(ctx, px + pw - 16f - bw, iy, bw, 20f, Lang.ru ? "Добавить" : "Add", a, true, () -> {
            String n = input.trim();
            if (!AltManager.valid(n)) { say(Lang.ru ? "Ник: 3-16 символов, только A-Z, 0-9 и _" : "Name: 3-16 chars, A-Z, 0-9 and _ only"); return; }
            say(AltManager.add(n) ? (Lang.ru ? "Добавлен: " : "Added: ") + n : (Lang.ru ? "Такой ник уже есть" : "Already in the list"));
            input = "";
        });

        // список
        List<String> alts = AltManager.list();
        float listTop = py + 72f, rowH = 26f, viewH = ph - 72f - 52f;
        float maxScroll = Math.max(0f, alts.size() * (rowH + 4f) - viewH);
        scroll = MathHelper.clamp(scroll, 0f, maxScroll);
        if (alts.isEmpty()) Render2D.text(ctx, Lang.ru ? "Список пуст — добавь ник или нажми «Случайный»." : "List is empty — add a name or press Random.", px + 20f, listTop + 6f, ColorUtil.alpha(0xFF8E8EA0, a));
        ctx.enableScissor((int) px, (int) listTop, (int) (px + pw), (int) (listTop + viewH));
        for (int i = 0; i < alts.size(); i++) {
            final String name = alts.get(i);
            float y = listTop - scroll + i * (rowH + 4f);
            if (y + rowH < listTop || y > listTop + viewH) continue;
            boolean isCur = name.equals(AltManager.current());
            Render2D.rect(ctx, px + 16f, y, pw - 32f, rowH, 8f, ColorUtil.alpha(isCur ? 0xFF3A0E16 : 0xFF2A1015, 0.95f * a), ColorUtil.alpha(0xFF1E0A0E, 0.95f * a));
            if (isCur) Render2D.border(ctx, px + 16f, y, pw - 32f, rowH, 8f, 0.8f * a);
            Render2D.text(ctx, name, px + 28f, y + 9f, ColorUtil.alpha(0xFFFFFFFF, a));
            button(ctx, px + pw - 16f - 8f - 24f, y + 4f, 24f, 18f, "X", a, false, () -> { AltManager.remove(name); say((Lang.ru ? "Удалён: " : "Removed: ") + name); });
            button(ctx, px + pw - 16f - 8f - 24f - 4f - 64f, y + 4f, 64f, 18f, Lang.ru ? "Выбрать" : "Use", a, true, () -> say(AltManager.apply(name) ? (Lang.ru ? "Теперь ты: " : "You are now: ") + name : (Lang.ru ? "Ошибка" : "Error")));
        }
        ctx.disableScissor();

        // нижние кнопки
        float by = py + ph - 40f;
        float third = (pw - 32f - 12f) / 3f;
        button(ctx, px + 16f, by, third, 22f, Lang.ru ? "Случайный" : "Random", a, false, () -> {
            String n = AltManager.random();
            AltManager.add(n);
            say(AltManager.apply(n) ? (Lang.ru ? "Теперь ты: " : "You are now: ") + n : "?");
        });
        button(ctx, px + 16f + third + 6f, by, third, 22f, Lang.ru ? "Оригинал" : "Original", a, false, () ->
            say(AltManager.restoreOriginal() ? (Lang.ru ? "Вернул твой аккаунт" : "Original account restored") : (Lang.ru ? "Ты ещё не менял ник" : "You haven't switched yet")));
        button(ctx, px + 16f + (third + 6f) * 2f, by, third, 22f, Lang.ru ? "Назад" : "Back", a, true, this::close);

        String note = Lang.ru ? "Офлайн-ники: работают на серверах без лицензионной проверки." : "Offline names: work on servers without online auth.";
        Render2D.text(ctx, note, px + 16f, py + ph - 14f, ColorUtil.alpha(0xFFB08A90, 0.8f * a));
        if (System.currentTimeMillis() < statusUntil) {
            Render2D.text(ctx, status, px + (pw - Render2D.width(status)) / 2f, py + 31f, ColorUtil.alpha(0xFFFFE08A, a));
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        focused = false;
        if (button == 0) {
            for (int i = btns.size() - 1; i >= 0; i--) {
                Btn b = btns.get(i);
                if (x >= b.x() && x <= b.x() + b.w() && y >= b.y() && y <= b.y() + b.h()) { b.action().run(); return true; }
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double h, double v) {
        scroll -= (float) v * 24f;
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (focused && input.length() < 16 && (Character.isLetterOrDigit(chr) && chr < 128 || chr == '_')) { input += chr; return true; }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (focused) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !input.isEmpty()) input = input.substring(0, input.length() - 1);
            else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) {
                String n = input.trim();
                if (AltManager.valid(n)) { AltManager.add(n); say((Lang.ru ? "Добавлен: " : "Added: ") + n); input = ""; }
                else say(Lang.ru ? "Ник: 3-16 символов, только A-Z, 0-9 и _" : "Name: 3-16 chars, A-Z, 0-9 and _ only");
            } else if (keyCode == GLFW.GLFW_KEY_ESCAPE) focused = false;
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { close(); return true; }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }
}
