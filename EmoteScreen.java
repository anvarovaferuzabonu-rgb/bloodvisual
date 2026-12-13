package dev.blood.visual.gui;

import dev.blood.visual.BloodVisual;
import dev.blood.visual.emote.EmoteManager;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.impl.AnimationsModule;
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

/** Меню анимаций (клавиша B): сетка эмоций + кнопка «Стоп». */
public final class EmoteScreen extends Screen {
    private static final int COLS = 3;
    private static final float CW = 104f, CH = 30f, GAP = 8f;

    private final Anim.Smooth open = new Anim.Smooth(0f, 12f);
    private final float[] hover = new float[EmoteManager.NAMES.length + 1];
    private long last = System.nanoTime();

    public EmoteScreen() { super(Text.literal("Animations")); }

    @Override public boolean shouldPause() { return false; }

    private int rows() { return (EmoteManager.NAMES.length + COLS - 1) / COLS; }
    private float panelH() { return rows() * (CH + GAP) + 26f + 56f; }

    private float[] cell(int i) {
        float gw = COLS * CW + (COLS - 1) * GAP;
        float x0 = (width - gw) / 2f, y0 = (height - panelH()) / 2f + 50f;
        if (i < EmoteManager.NAMES.length) {
            return new float[]{x0 + (i % COLS) * (CW + GAP), y0 + (i / COLS) * (CH + GAP), CW, CH};
        }
        return new float[]{x0, y0 + rows() * (CH + GAP) + 2f, gw, 26f}; // Стоп
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        open.target = 1f;
        float a = MathHelper.clamp(open.update(), 0f, 1f);
        renderBackground(ctx, mx, my, delta);

        float pw = COLS * CW + (COLS - 1) * GAP + 36f, ph = panelH();
        float px = (width - pw) / 2f, py = (height - ph) / 2f + (1f - Anim.easeOutCubic(a)) * 16f;
        Render2D.glow(ctx, px, py, pw, ph, 14f, 22f, 0.25f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, pw, ph, 14f, ColorUtil.alpha(0xFF232328, 0.95f * a), ColorUtil.alpha(0xFF161619, 0.95f * a));
        Render2D.border(ctx, px, py, pw, ph, 14f, 0.4f * a);
        Render2D.drop(ctx, px + 24f, py + 22f, 7f, a);
        Render2D.gradientText(ctx, Lang.tr("Animations menu"), px + 42f, py + 18f, a);

        for (int i = 0; i <= EmoteManager.NAMES.length; i++) {
            float[] c = cell(i);
            c[1] += (1f - Anim.easeOutCubic(a)) * 10f;
            boolean over = mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3];
            hover[i] += ((over ? 1f : 0f) - hover[i]) * (1f - (float) Math.exp(-16f * dt));
            boolean sel = i < EmoteManager.NAMES.length && EmoteManager.current() == i;
            float h = hover[i];
            float mixv = Math.max(h, sel ? 1f : 0f);
            int c1 = ColorUtil.lerp(0xFF2C2C31, ColorUtil.alpha(Theme.accent(), 0.55f), mixv);
            int c2 = ColorUtil.lerp(0xFF2C2C31, ColorUtil.alpha(Theme.accent2(), 0.55f), mixv);
            Render2D.rect(ctx, c[0], c[1], c[2], c[3], 9f, ColorUtil.alpha(c1, a), ColorUtil.alpha(c2, a));
            if (h > 0.02f || sel) Render2D.border(ctx, c[0], c[1], c[2], c[3], 9f, (0.3f + 0.6f * h) * a);
            String n = Lang.tr(i < EmoteManager.NAMES.length ? EmoteManager.NAMES[i] : "Stop");
            Render2D.text(ctx, n, c[0] + (c[2] - Render2D.width(n)) / 2f, c[1] + (c[3] - 8f) / 2f, ColorUtil.alpha(Theme.TEXT, a));
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button != 0) return super.mouseClicked(mx, my, button);
        for (int i = 0; i <= EmoteManager.NAMES.length; i++) {
            float[] c = cell(i);
            if (mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
                if (i < EmoteManager.NAMES.length) {
                    AnimationsModule am = ModuleManager.INSTANCE.get(AnimationsModule.class);
                    EmoteManager.start(i, am.autoThird.get());
                } else {
                    EmoteManager.stop();
                }
                close();
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || BloodVisual.emoteKey.matchesKey(keyCode, scanCode)) {
            close();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }
}
