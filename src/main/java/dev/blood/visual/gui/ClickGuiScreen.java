package dev.blood.visual.gui;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.Setting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleConsumer;

/**
 * Blood Visual ClickGUI. Слева — плавающая панель страниц, в центре окно с вкладками
 * Visuals / HUD / Utilities, справа — панель настроек выбранного модуля.
 * ЛКМ по карточке — вкл/выкл, ПКМ — настройки.
 */
public final class ClickGuiScreen extends Screen {
    private interface Click { void on(double mx, double my, int button); }
    private interface Drag { void to(double mx, double my); }

    private record Hit(float x, float y, float w, float h, float[] clip, Click click) {
        boolean contains(double mx, double my) {
            if (clip != null && (mx < clip[0] || mx > clip[0] + clip[2] || my < clip[1] || my > clip[1] + clip[3])) return false;
            return mx >= x && mx <= x + w && my >= y && my <= y + h;
        }
    }

    private static final Category[] CATS = Category.values();
    private static final float PW = 124f, GAP = 8f, SBW = 28f, TAB_W = 62f, CARD_H = 28f;
    private static final int BG_A = 0xFF232328, BG_B = 0xFF161619, CARD = 0xFF2C2C31;
    private static final int WHITE = 0xFFFFFFFF;

    private static final float[][] PRESETS = {   // hue, sat, shift
        {0.985f, 0.80f,  0.02f},  // Blood (по умолчанию)
        {0.93f,  0.60f, -0.04f},  // Rose
        {0.04f,  0.85f,  0.03f},  // Ember
        {0.74f,  0.55f, -0.22f},  // Violet -> cyan
        {0.55f,  0.55f,  0.05f},  // Ice
        {0.00f,  0.00f,  0.00f}   // Mono
    };

    private final KeyBinding openKey;
    private final Anim.Smooth open = new Anim.Smooth(0f, 11f);
    private final Anim.Smooth tabAnim = new Anim.Smooth(0f, 16f);
    private final Anim.Smooth scrollAnim = new Anim.Smooth(0f, 16f);
    private final Anim.Smooth panelA = new Anim.Smooth(0f, 14f);
    private final List<Hit> hits = new ArrayList<>();

    private float[] clip;
    private Drag drag;
    private boolean closing;
    private int page, tab;                // page: 0 modules, 1 theme, 2 about
    private Module selected, shown;
    private float scrollTarget, maxScroll;

    public ClickGuiScreen(KeyBinding openKey) {
        super(Text.literal("Blood Visual"));
        this.openKey = openKey;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void tick() {
        if (closing && open.value < 0.03f) close();
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(null);
    }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        open.target = closing ? 0f : 1f;
        float a = MathHelper.clamp(open.update(), 0f, 1f);

        renderBackground(ctx, mx, my, delta); // ванильный blur фона + затемнение

        hits.clear();
        clip = null;

        float W = MathHelper.clamp(width - SBW - GAP * 2 - PW - 24f, 300f, 420f);
        float H = Math.min(250f, height - 24f);
        float gw = SBW + GAP + W + GAP + PW;
        float gx = (width - gw) / 2f;
        float gy = (height - H) / 2f + (1f - Anim.easeOutCubic(a)) * 20f;
        float wx = gx + SBW + GAP;

        drawSidebar(ctx, gx, gy, H, a);

        Render2D.glow(ctx, wx, gy, W, H, 14f, 22f, 0.22f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, wx, gy, W, H, 14f, ColorUtil.alpha(BG_A, 0.95f * a), ColorUtil.alpha(BG_B, 0.95f * a));
        Render2D.ring(ctx, wx, gy, W, H, 14f, -1f, 0f, 0.08f * a, 0.08f * a, WHITE, WHITE);
        drawHeader(ctx, wx, gy, W, a);

        float cx = wx + 12f, cy = gy + 40f, cw = W - 24f, ch = H - 40f - 24f;
        ctx.enableScissor((int) cx, (int) cy, (int) (cx + cw), (int) (cy + ch));
        clip = new float[]{cx, cy, cw, ch};
        switch (page) {
            case 1 -> drawTheme(ctx, cx, cy, cw, a);
            case 2 -> drawAbout(ctx, cx, cy, cw, a);
            default -> drawModules(ctx, cx, cy, cw, ch, a);
        }
        ctx.disableScissor();
        clip = null;

        if (page == 0) {
            Render2D.text(ctx, "ЛКМ — вкл/выкл     ПКМ — настройки", wx + 14f, gy + H - 17f, ColorUtil.alpha(Theme.SUB, 0.8f * a));
        }
        drawPanel(ctx, wx + W + GAP, gy, a);
    }

    // ------------------------------------------------------------------ sidebar / header
    private void drawSidebar(DrawContext ctx, float gx, float gy, float H, float a) {
        float sh = 3 * 30f + 10f, sy = gy + (H - sh) / 2f;
        Render2D.rect(ctx, gx, sy, SBW, sh, 11f, ColorUtil.alpha(BG_A, 0.95f * a), ColorUtil.alpha(BG_B, 0.95f * a));
        Render2D.ring(ctx, gx, sy, SBW, sh, 11f, -1f, 0f, 0.08f * a, 0.08f * a, WHITE, WHITE);
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            float icx = gx + SBW / 2f, icy = sy + 20f + i * 30f;
            boolean sel = page == i;
            if (sel) {
                Render2D.rect(ctx, gx + 3f, icy - 12f, SBW - 6f, 24f, 8f,
                    ColorUtil.alpha(Theme.accent(), 0.30f * a), ColorUtil.alpha(Theme.accent2(), 0.30f * a));
            }
            int ic = ColorUtil.alpha(sel ? Theme.TEXT : Theme.SUB, a);
            if (i == 0) {            // сетка модулей
                for (int k = 0; k < 4; k++) {
                    Render2D.rect(ctx, icx - 5f + (k % 2) * 6f, icy - 5f + (k / 2) * 6f, 4f, 4f, 1f, ic, ic);
                }
            } else if (i == 1) {     // тема — градиентный круг
                Render2D.rect(ctx, icx - 5.5f, icy - 5.5f, 11f, 11f, 5.5f,
                    ColorUtil.alpha(Theme.accent(), a), ColorUtil.alpha(Theme.accent2(), a));
            } else {                 // about — капля-логотип
                Render2D.drop(ctx, icx, icy, 4.6f, a);
            }
            hitL(gx + 3f, icy - 12f, SBW - 6f, 24f, (x, y, b) -> { page = idx; scrollTarget = 0f; scrollAnim.value = 0f; });
        }
    }

    private void drawHeader(DrawContext ctx, float wx, float wy, float W, float a) {
        // macOS-кнопка закрытия
        Render2D.rect(ctx, wx + 12f, wy + 12f, 11f, 11f, 5.5f, ColorUtil.alpha(0xFFFF5F57, a), ColorUtil.alpha(0xFFFF5F57, a));
        hitL(wx + 10f, wy + 10f, 15f, 15f, (x, y, b) -> closing = true);

        float ty = wy + 8f;
        if (page == 0) {
            float total = TAB_W * CATS.length, tx = wx + (W - total) / 2f;
            Render2D.rect(ctx, tx, ty, total, 20f, 10f, ColorUtil.alpha(WHITE, 0.05f * a), ColorUtil.alpha(WHITE, 0.05f * a));
            tabAnim.target = tab * TAB_W;
            float off = tabAnim.update();
            Render2D.rect(ctx, tx + off, ty, TAB_W, 20f, 10f, ColorUtil.alpha(WHITE, 0.12f * a), ColorUtil.alpha(WHITE, 0.12f * a));
            for (int i = 0; i < CATS.length; i++) {
                final int idx = i;
                String n = CATS[i].title;
                Render2D.text(ctx, n, tx + i * TAB_W + (TAB_W - Render2D.width(n)) / 2f, ty + 6f,
                    ColorUtil.alpha(i == tab ? Theme.TEXT : Theme.SUB, a));
                hitL(tx + i * TAB_W, ty, TAB_W, 20f, (x, y, b) -> {
                    tab = idx; scrollTarget = 0f; scrollAnim.value = 0f; selected = null;
                });
            }
        } else {
            String t = page == 1 ? "Theme" : "About";
            Render2D.text(ctx, t, wx + (W - Render2D.width(t)) / 2f, ty + 6f, ColorUtil.alpha(Theme.TEXT, a));
        }
        Render2D.drop(ctx, wx + W - 22f, wy + 18f, 6.5f, a); // логотип
    }

    // ------------------------------------------------------------------ modules page
    private void drawModules(DrawContext ctx, float cx, float cy, float cw, float ch, float a) {
        List<Module> list = ModuleManager.INSTANCE.in(CATS[tab]);
        float colW = (cw - 8f - 8f) / 2f; // зазор между колонками + место под скроллбар
        int rows = (list.size() + 1) / 2;
        float total = Math.max(0f, rows * (CARD_H + 6f) - 6f);
        maxScroll = Math.max(0f, total - ch);
        scrollTarget = MathHelper.clamp(scrollTarget, 0f, maxScroll);
        scrollAnim.target = scrollTarget;
        float sc = scrollAnim.update();

        for (int i = 0; i < list.size(); i++) {
            final Module m = list.get(i);
            float x = cx + (i % 2) * (colW + 8f);
            float y = cy - sc + (i / 2) * (CARD_H + 6f);
            if (y + CARD_H < cy || y > cy + ch) continue;
            float sw = m.guiSwitch.update();

            Render2D.rect(ctx, x, y, colW, CARD_H, 8f, ColorUtil.alpha(CARD, 0.95f * a), ColorUtil.alpha(CARD, 0.95f * a));
            Render2D.ring(ctx, x, y, colW, CARD_H, 8f, -1f, 0f, 0.07f * a, 0.07f * a, WHITE, WHITE);
            if (sw > 0.01f) Render2D.border(ctx, x, y, colW, CARD_H, 8f, 0.55f * sw * a);
            if (m == selected) Render2D.border(ctx, x, y, colW, CARD_H, 8f, 0.95f * a);

            Render2D.text(ctx, m.name, x + 10f, y + 10f, ColorUtil.alpha(Theme.TEXT, a));
            if (!m.settings.isEmpty()) { // три точки = у модуля есть настройки
                for (int d = 0; d < 3; d++) {
                    Render2D.rect(ctx, x + colW - 10f - 28f - 17f + d * 4f, y + 13f, 2f, 2f, 1f,
                        ColorUtil.alpha(Theme.SUB, 0.7f * a), ColorUtil.alpha(Theme.SUB, 0.7f * a));
                }
            }
            switchWidget(ctx, x + colW - 10f - 28f, y + 7f, sw, a);

            hit(x, y, colW, CARD_H, (mx, my, b) -> {
                if (b == 0) m.toggle();
                else if (b == 1 && !m.settings.isEmpty()) { selected = m; shown = m; }
            });
        }

        if (maxScroll > 0f) { // тонкий скроллбар справа
            float th = Math.max(18f, ch * ch / (ch + maxScroll));
            float ty = cy + MathHelper.clamp(sc / maxScroll, 0f, 1f) * (ch - th);
            Render2D.rect(ctx, cx + cw - 3f, cy, 3f, ch, 1.5f, ColorUtil.alpha(WHITE, 0.05f * a), ColorUtil.alpha(WHITE, 0.05f * a));
            Render2D.rect(ctx, cx + cw - 3f, ty, 3f, th, 1.5f, ColorUtil.alpha(WHITE, 0.30f * a), ColorUtil.alpha(WHITE, 0.30f * a));
        }
    }

    // ------------------------------------------------------------------ settings panel
    private static float rowH(Setting<?> s) {
        if (s instanceof NumberSetting) return 32f;
        if (s instanceof ModeSetting) return 38f;
        return 22f;
    }

    private void drawPanel(DrawContext ctx, float px, float py, float a) {
        panelA.target = selected != null ? 1f : 0f;
        float pv = panelA.update();
        float pa = pv * a;
        if (pa < 0.03f || shown == null) return;
        Module m = shown;

        float h = 36f;
        for (Setting<?> s : m.settings) h += rowH(s);
        py += (1f - pv) * 8f;

        Render2D.glow(ctx, px, py, PW, h, 12f, 16f, 0.18f * pa, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, PW, h, 12f, ColorUtil.alpha(BG_A, 0.95f * pa), ColorUtil.alpha(BG_B, 0.95f * pa));
        Render2D.ring(ctx, px, py, PW, h, 12f, -1f, 0f, 0.08f * pa, 0.08f * pa, WHITE, WHITE);
        Render2D.text(ctx, m.name, px + 12f, py + 11f, ColorUtil.alpha(Theme.TEXT, pa));
        Render2D.rect(ctx, px + 12f, py + 24f, PW - 24f, 1f, 0f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));

        float sy = py + 33f;
        for (Setting<?> s : m.settings) {
            if (s instanceof NumberSetting ns) {
                Render2D.text(ctx, ns.name, px + 12f, sy, ColorUtil.alpha(Theme.TEXT, pa));
                String val = ns.display();
                float vw = Render2D.width(val) + 8f;
                Render2D.rect(ctx, px + PW - 12f - vw, sy - 3f, vw, 12f, 4f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));
                Render2D.text(ctx, val, px + PW - 12f - vw + 4f, sy - 1f, ColorUtil.alpha(Theme.SUB, pa));
                slider(ctx, px + 12f, sy + 19f, PW - 24f, (float) ns.fraction(), pa, ns::setFraction, null);
            } else if (s instanceof BoolSetting bs) {
                Render2D.text(ctx, bs.name, px + 12f, sy + 3f, ColorUtil.alpha(Theme.TEXT, pa));
                switchWidget(ctx, px + PW - 12f - 28f, sy + 1f, bs.anim.update(), pa);
                hitL(px + 12f, sy - 2f, PW - 24f, 20f, (x, y, b) -> bs.toggle());
            } else if (s instanceof ModeSetting ms) {
                Render2D.text(ctx, ms.name, px + 12f, sy, ColorUtil.alpha(Theme.TEXT, pa));
                float bx = px + 12f, by = sy + 13f, bw = PW - 24f;
                Render2D.rect(ctx, bx, by, bw, 16f, 8f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));
                String cur = ms.current();
                Render2D.text(ctx, cur, bx + (bw - Render2D.width(cur)) / 2f, by + 4f, ColorUtil.alpha(Theme.TEXT, pa));
                Render2D.text(ctx, "<", bx + 6f, by + 4f, ColorUtil.alpha(Theme.SUB, pa));
                Render2D.text(ctx, ">", bx + bw - 12f, by + 4f, ColorUtil.alpha(Theme.SUB, pa));
                hit(bx, by, bw, 16f, (x, y, b) -> { if (b == 0) ms.next(); else if (b == 1) ms.prev(); });
            }
            sy += rowH(s);
        }
    }

    // ------------------------------------------------------------------ theme page
    private void drawTheme(DrawContext ctx, float cx, float cy, float cw, float a) {
        Render2D.text(ctx, "Accent color", cx + 4f, cy + 2f, ColorUtil.alpha(Theme.TEXT, a));

        final float bx = cx + 4f, by = cy + 22f, bw = 168f, bh = 112f;
        int hueC = ColorUtil.alpha(ColorUtil.hsb(Theme.hue, 1f, 1f), a);
        int white = ColorUtil.alpha(WHITE, a);
        Render2D.quad4(ctx, bx, by, bw, bh, white, hueC, hueC, white);
        Render2D.quad4(ctx, bx, by, bw, bh, 0x00000000, 0x00000000, ColorUtil.alpha(0xFF000000, a), ColorUtil.alpha(0xFF000000, a));
        Render2D.border(ctx, bx, by, bw, bh, 0f, 0.4f * a);
        float kx = bx + Theme.sat * bw, ky = by + (1f - Theme.bri) * bh;
        Render2D.rect(ctx, kx - 5f, ky - 5f, 10f, 10f, 5f, ColorUtil.alpha(0xFF000000, 0.85f * a), ColorUtil.alpha(0xFF000000, 0.85f * a));
        Render2D.rect(ctx, kx - 4f, ky - 4f, 8f, 8f, 4f, white, white);
        hitL(bx, by, bw, bh, (x, y, b) -> {
            pickSB(x, y, bx, by, bw, bh);
            drag = (dx, dy) -> pickSB(dx, dy, bx, by, bw, bh);
        });

        final float hy = by + bh + 12f;
        for (int i = 0; i < 6; i++) {
            int c0 = ColorUtil.alpha(ColorUtil.hsb(i / 6f, 1f, 1f), a);
            int c1 = ColorUtil.alpha(ColorUtil.hsb((i + 1) / 6f, 1f, 1f), a);
            Render2D.quad4(ctx, bx + i * bw / 6f, hy, bw / 6f + 0.5f, 10f, c0, c1, c1, c0);
        }
        Render2D.rect(ctx, bx + Theme.hue * bw - 3f, hy - 3f, 6f, 16f, 3f, white, white);
        hitL(bx, hy - 4f, bw, 18f, (x, y, b) -> {
            Theme.hue = (float) MathHelper.clamp((x - bx) / bw, 0.0, 0.999);
            drag = (dx, dy) -> Theme.hue = (float) MathHelper.clamp((dx - bx) / bw, 0.0, 0.999);
        });

        float rx = cx + 196f, rw = cw - 200f;
        Render2D.glow(ctx, rx, cy + 22f, rw, 48f, 12f, 16f, 0.35f * a, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, rx, cy + 22f, rw, 48f, 12f, ColorUtil.alpha(Theme.accent(), 0.95f * a), ColorUtil.alpha(Theme.accent2(), 0.95f * a));
        Render2D.drop(ctx, rx + 24f, cy + 46f, 8f, a);
        Render2D.text(ctx, "Blood Visual", rx + 44f, cy + 42f, ColorUtil.alpha(WHITE, a));

        Render2D.text(ctx, "Gradient shift", rx, cy + 82f, ColorUtil.alpha(Theme.TEXT, a));
        slider(ctx, rx, cy + 100f, rw, Theme.shift + 0.5f, a, t -> Theme.shift = (float) (t - 0.5), clip);

        Render2D.text(ctx, "Presets", rx, cy + 118f, ColorUtil.alpha(Theme.TEXT, a));
        for (int i = 0; i < PRESETS.length; i++) {
            final float[] pr = PRESETS[i];
            float sx = rx + i * 26f, sy = cy + 136f;
            int ca = ColorUtil.hsb(pr[0], pr[1], 1f), cb = Theme.accent2Of(pr[0], pr[1], pr[2], 1f);
            Render2D.rect(ctx, sx, sy, 20f, 20f, 10f, ColorUtil.alpha(ca, a), ColorUtil.alpha(cb, a));
            hitL(sx, sy, 20f, 20f, (x, y, b) -> { Theme.hue = pr[0]; Theme.sat = pr[1]; Theme.shift = pr[2]; Theme.bri = 1f; });
        }
    }

    private void pickSB(double mx, double my, float bx, float by, float bw, float bh) {
        Theme.sat = (float) MathHelper.clamp((mx - bx) / bw, 0.0, 1.0);
        Theme.bri = (float) (1.0 - MathHelper.clamp((my - by) / bh, 0.0, 1.0));
    }

    // ------------------------------------------------------------------ about page
    private void drawAbout(DrawContext ctx, float cx, float cy, float cw, float a) {
        float mid = cx + cw / 2f;
        Render2D.drop(ctx, mid, cy + 44f, 22f, a);
        String t = "Blood Visual";
        Render2D.gradientText(ctx, t, mid - Render2D.width(t) / 2f, cy + 92f, a);
        centered(ctx, "v1.0.0  •  Fabric 1.21.4", mid, cy + 108f, Theme.SUB, a);
        centered(ctx, "Right Shift — открыть / закрыть меню", mid, cy + 134f, Theme.TEXT, a);
        centered(ctx, "ЛКМ по модулю — вкл/выкл", mid, cy + 148f, Theme.SUB, a);
        centered(ctx, "ПКМ по модулю — настройки справа", mid, cy + 160f, Theme.SUB, a);
    }

    private void centered(DrawContext ctx, String s, float mid, float y, int color, float a) {
        Render2D.text(ctx, s, mid - Render2D.width(s) / 2f, y, ColorUtil.alpha(color, a));
    }

    // ------------------------------------------------------------------ widgets
    private void switchWidget(DrawContext ctx, float x, float y, float t, float a) {
        int off = ColorUtil.alpha(0xFF55555C, a);
        Render2D.rect(ctx, x, y, 28f, 14f, 7f,
            ColorUtil.lerp(off, ColorUtil.alpha(Theme.accent(), 0.95f * a), t),
            ColorUtil.lerp(off, ColorUtil.alpha(Theme.accent2(), 0.95f * a), t));
        Render2D.rect(ctx, x + 2f + t * 14f, y + 2f, 10f, 10f, 5f, ColorUtil.alpha(WHITE, a), ColorUtil.alpha(WHITE, a));
    }

    private void slider(DrawContext ctx, final float x, float y, final float w, float t, float a,
                        DoubleConsumer onT, float[] hitClip) {
        t = MathHelper.clamp(t, 0f, 1f);
        Render2D.rect(ctx, x, y, w, 3f, 1.5f, ColorUtil.alpha(WHITE, 0.14f * a), ColorUtil.alpha(WHITE, 0.14f * a));
        Render2D.rect(ctx, x, y, Math.max(3f, w * t), 3f, 1.5f, ColorUtil.alpha(Theme.accent(), a),
            ColorUtil.alpha(ColorUtil.lerp(Theme.accent(), Theme.accent2(), t), a));
        Render2D.rect(ctx, x + w * t - 4f, y - 2.5f, 8f, 8f, 4f, ColorUtil.alpha(WHITE, a), ColorUtil.alpha(WHITE, a));
        hitIn(x - 4f, y - 7f, w + 8f, 18f, hitClip, (mx, my, b) -> {
            if (b != 0) return;
            onT.accept(MathHelper.clamp((mx - x) / w, 0.0, 1.0));
            drag = (dx, dy) -> onT.accept(MathHelper.clamp((dx - x) / w, 0.0, 1.0));
        });
    }

    private void hit(float x, float y, float w, float h, Click c) { hits.add(new Hit(x, y, w, h, clip, c)); }
    private void hitIn(float x, float y, float w, float h, float[] cl, Click c) { hits.add(new Hit(x, y, w, h, cl, c)); }
    private void hitL(float x, float y, float w, float h, Click c) {
        hits.add(new Hit(x, y, w, h, clip, (mx, my, b) -> { if (b == 0) c.on(mx, my, b); }));
    }

    // ------------------------------------------------------------------ input
    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 || button == 1) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.contains(mx, my)) { h.click().on(mx, my, button); return true; }
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (drag != null) { drag.to(mx, my); return true; }
        return super.mouseDragged(mx, my, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        drag = null;
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double horizontal, double vertical) {
        if (page == 0) scrollTarget = MathHelper.clamp(scrollTarget - (float) vertical * 28f, 0f, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || openKey.matchesKey(keyCode, scanCode)) {
            closing = true; // плавное закрытие; окно реально закроется в tick()
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
