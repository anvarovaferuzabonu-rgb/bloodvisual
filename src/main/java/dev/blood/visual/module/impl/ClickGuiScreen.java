package dev.blood.visual.gui;

import dev.blood.visual.ai.GeminiClient;
import dev.blood.visual.config.ConfigManager;
import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;
import dev.blood.visual.module.ModuleManager;
import dev.blood.visual.module.setting.BoolSetting;
import dev.blood.visual.module.setting.ModeSetting;
import dev.blood.visual.module.setting.NumberSetting;
import dev.blood.visual.module.setting.Setting;
import dev.blood.visual.module.setting.TextSetting;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.HookStatus;
import dev.blood.visual.util.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * Blood Visual ClickGUI. Слева — панель страниц (модули / тема / конфиги / о моде), в центре окно с
 * вкладками Visuals / HUD / Utilities, справа — панель настроек. ЛКМ по карточке — вкл/выкл, ПКМ — настройки.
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
    private static final int BG_A = 0xFF232328, BG_B = 0xFF161619, CARD = 0xFF2C2C31, WHITE = 0xFFFFFFFF;

    private static final float[][] PRESETS = {   // hue, sat, shift
        {0.985f, 0.80f,  0.02f},  // Blood (по умолчанию)
        {0.93f,  0.60f, -0.04f},  // Rose
        {0.04f,  0.85f,  0.03f},  // Ember
        {0.74f,  0.55f, -0.22f},  // Violet -> cyan
        {0.55f,  0.55f,  0.05f},  // Ice
        {0.00f,  0.00f,  0.00f}   // Mono
    };

    private final KeyBinding openKey;
    private final Screen parent;
    private final Anim.Smooth open = new Anim.Smooth(0f, 11f);
    private final Anim.Smooth tabAnim = new Anim.Smooth(0f, 16f);
    private final Anim.Smooth scrollAnim = new Anim.Smooth(0f, 16f);
    private final Anim.Smooth panelA = new Anim.Smooth(0f, 14f);
    private final List<Hit> hits = new ArrayList<>();

    private float[] clip;
    private Drag drag;
    private boolean closing;
    private int page, tab;                 // page: 0 модули, 1 тема, 2 конфиги, 3 о моде
    private Module selected, shown, hovered, bindingModule;
    private float scrollTarget, maxScroll;
    private double mouseXs, mouseYs;

    // ввод текста
    private Object focusKey;
    private Supplier<String> focusGet;
    private Consumer<String> focusSet;

    // Gemini
    private static final String AI_INPUT = "aiinput", AI_KEY = "aikey", AI_MODEL = "aimodel";
    private String aiInput = "";
    private boolean aiStick, aiSetup;
    private int aiLastCount;

    // конфиги
    private String cfgName = "";
    private List<String> cfgList = new ArrayList<>();
    private String status = "";
    private long statusUntil;

    public ClickGuiScreen(KeyBinding openKey, Screen parent) {
        super(Text.literal("Blood Visual"));
        this.openKey = openKey;
        this.parent = parent;
    }

    @Override public boolean shouldPause() { return false; }

    @Override
    public void tick() {
        if (closing && open.value < 0.03f) close();
    }

    @Override
    public void close() {
        try { ConfigManager.save("default"); } catch (Throwable ignored) { }
        if (client != null) client.setScreen(parent);
    }

    private void say(String s) { status = s; statusUntil = System.currentTimeMillis() + 3000; }
    private void refreshCfg() { cfgList = ConfigManager.list(); }

    // ------------------------------------------------------------------ render
    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        mouseXs = mx; mouseYs = my;
        open.target = closing ? 0f : 1f;
        float a = MathHelper.clamp(open.update(), 0f, 1f);

        renderBackground(ctx, mx, my, delta);

        hits.clear();
        clip = null;
        hovered = null;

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
            case 2 -> drawConfigs(ctx, cx, cy, cw, ch, a);
            case 3 -> drawAbout(ctx, cx, cy, cw, a);
            case 4 -> drawAi(ctx, cx, cy, cw, ch, a);
            default -> drawModules(ctx, cx, cy, cw, ch, a);
        }
        ctx.disableScissor();
        clip = null;

        // подвал: описание функции под курсором / подсказка / статус
        String foot;
        int fcol = Theme.SUB;
        if (System.currentTimeMillis() < statusUntil) { foot = status; fcol = Theme.TEXT; }
        else if (page == 0 && hovered != null) foot = Lang.desc(hovered.name, hovered.description);
        else if (page == 0 && selected != null) foot = Lang.desc(selected.name, selected.description);
        else if (page == 0) foot = Lang.ru ? "ЛКМ — вкл/выкл     ПКМ — настройки (на русском)" : "LMB — toggle     RMB — settings";
        else foot = "";
        Render2D.text(ctx, fit(foot, W - 28f), wx + 14f, gy + H - 17f, ColorUtil.alpha(fcol, 0.9f * a));

        drawPanel(ctx, wx + W + GAP, gy, a);
    }

    private String fit(String s, float maxW) {
        if (Render2D.width(s) <= maxW) return s;
        String t = s;
        while (t.length() > 1 && Render2D.width(t + "..") > maxW) t = t.substring(0, t.length() - 1);
        return t + "..";
    }

    // ------------------------------------------------------------------ sidebar / header
    private void drawSidebar(DrawContext ctx, float gx, float gy, float H, float a) {
        float sh = 5 * 30f + 10f, sy = gy + (H - sh) / 2f;
        Render2D.rect(ctx, gx, sy, SBW, sh, 11f, ColorUtil.alpha(BG_A, 0.95f * a), ColorUtil.alpha(BG_B, 0.95f * a));
        Render2D.ring(ctx, gx, sy, SBW, sh, 11f, -1f, 0f, 0.08f * a, 0.08f * a, WHITE, WHITE);
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            float icx = gx + SBW / 2f, icy = sy + 20f + i * 30f;
            boolean sel = page == i;
            if (sel) {
                Render2D.rect(ctx, gx + 3f, icy - 12f, SBW - 6f, 24f, 8f,
                    ColorUtil.alpha(Theme.accent(), 0.30f * a), ColorUtil.alpha(Theme.accent2(), 0.30f * a));
            }
            int ic = ColorUtil.alpha(sel ? Theme.TEXT : Theme.SUB, a);
            if (i == 0) {            // сетка модулей
                for (int k = 0; k < 4; k++) Render2D.rect(ctx, icx - 5f + (k % 2) * 6f, icy - 5f + (k / 2) * 6f, 4f, 4f, 1f, ic, ic);
            } else if (i == 1) {     // тема — градиентный круг
                Render2D.rect(ctx, icx - 5.5f, icy - 5.5f, 11f, 11f, 5.5f, ColorUtil.alpha(Theme.accent(), a), ColorUtil.alpha(Theme.accent2(), a));
            } else if (i == 2) {     // конфиги — три полоски
                for (int k = 0; k < 3; k++) Render2D.rect(ctx, icx - 6f, icy - 5f + k * 5f, 12f, 2f, 1f, ic, ic);
            } else if (i == 3) {     // о моде — капля
                Render2D.drop(ctx, icx, icy, 4.6f, a);
            } else {                 // Gemini — искра
                Render2D.sparkle(ctx, icx, icy, 6.5f, a);
            }
            hitL(gx + 3f, icy - 12f, SBW - 6f, 24f, (x, y, b) -> {
                page = idx; scrollTarget = 0f; scrollAnim.value = 0f; focusKey = null;
                if (idx == 2) refreshCfg();
                if (idx == 4) { GeminiClient.ensureLoaded(); aiStick = true; aiSetup = false; }
            });
        }
    }

    private void drawHeader(DrawContext ctx, float wx, float wy, float W, float a) {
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
                String n = Lang.tr(CATS[i].title);
                Render2D.text(ctx, n, tx + i * TAB_W + (TAB_W - Render2D.width(n)) / 2f, ty + 6f, ColorUtil.alpha(i == tab ? Theme.TEXT : Theme.SUB, a));
                hitL(tx + i * TAB_W, ty, TAB_W, 20f, (x, y, b) -> { tab = idx; scrollTarget = 0f; scrollAnim.value = 0f; selected = null; });
            }
        } else {
            String t = Lang.tr(page == 1 ? "Theme" : page == 2 ? "Configs" : page == 4 ? "Gemini" : "About");
            Render2D.text(ctx, t, wx + (W - Render2D.width(t)) / 2f, ty + 6f, ColorUtil.alpha(Theme.TEXT, a));
        }

        // переключатель языка RU / EN
        float lx = wx + W - 22f - 40f, ly = wy + 10f;
        String lang = Lang.ru ? "RU" : "EN";
        Render2D.rect(ctx, lx, ly, 28f, 16f, 8f, ColorUtil.alpha(WHITE, 0.10f * a), ColorUtil.alpha(WHITE, 0.10f * a));
        Render2D.text(ctx, lang, lx + (28f - Render2D.width(lang)) / 2f, ly + 4f, ColorUtil.alpha(Theme.TEXT, a));
        hitL(lx, ly, 28f, 16f, (x, y, b) -> Lang.ru = !Lang.ru);

        Render2D.drop(ctx, wx + W - 22f, wy + 18f, 6.5f, a);
    }

    // ------------------------------------------------------------------ modules page
    private void drawModules(DrawContext ctx, float cx, float cy, float cw, float ch, float a) {
        List<Module> list = ModuleManager.INSTANCE.in(CATS[tab]);
        float colW = (cw - 8f - 8f) / 2f;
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

            if (mouseXs >= x && mouseXs <= x + colW && mouseYs >= Math.max(y, cy) && mouseYs <= Math.min(y + CARD_H, cy + ch)) hovered = m;

            Render2D.rect(ctx, x, y, colW, CARD_H, 8f, ColorUtil.alpha(CARD, 0.95f * a), ColorUtil.alpha(CARD, 0.95f * a));
            Render2D.ring(ctx, x, y, colW, CARD_H, 8f, -1f, 0f, 0.07f * a, 0.07f * a, WHITE, WHITE);
            if (sw > 0.01f) Render2D.border(ctx, x, y, colW, CARD_H, 8f, 0.55f * sw * a);
            if (m == selected) Render2D.border(ctx, x, y, colW, CARD_H, 8f, 0.95f * a);

            Render2D.text(ctx, fit(m.name, colW - 64f), x + 10f, y + 10f, ColorUtil.alpha(Theme.TEXT, a));
            if (m.bind > 0) { // метка бинда на карточке
                String bk = "[" + keyName(m.bind) + "]";
                Render2D.text(ctx, fit(bk, 40f), x + colW - 10f - 28f - 22f - Math.min(40f, Render2D.width(bk)), y + 10f, ColorUtil.alpha(Theme.accent(), 0.9f * a));
            }
            {
                for (int d = 0; d < 3; d++) {
                    Render2D.rect(ctx, x + colW - 10f - 28f - 17f + d * 4f, y + 13f, 2f, 2f, 1f,
                        ColorUtil.alpha(Theme.SUB, 0.7f * a), ColorUtil.alpha(Theme.SUB, 0.7f * a));
                }
            }
            switchWidget(ctx, x + colW - 10f - 28f, y + 7f, sw, a);

            hit(x, y, colW, CARD_H, (mx, my, b) -> {
                if (b == 0) m.toggle();
                else if (b == 1) { selected = m; shown = m; focusKey = null; }
            });
        }

        scrollbar(ctx, cx, cy, cw, ch, sc, a);
    }

    private void scrollbar(DrawContext ctx, float cx, float cy, float cw, float ch, float sc, float a) {
        if (maxScroll <= 0f) return;
        float th = Math.max(18f, ch * ch / (ch + maxScroll));
        float ty = cy + MathHelper.clamp(sc / maxScroll, 0f, 1f) * (ch - th);
        Render2D.rect(ctx, cx + cw - 3f, cy, 3f, ch, 1.5f, ColorUtil.alpha(WHITE, 0.05f * a), ColorUtil.alpha(WHITE, 0.05f * a));
        Render2D.rect(ctx, cx + cw - 3f, ty, 3f, th, 1.5f, ColorUtil.alpha(WHITE, 0.30f * a), ColorUtil.alpha(WHITE, 0.30f * a));
    }

    // ------------------------------------------------------------------ settings panel
    private static float rowH(Setting<?> s) {
        if (s instanceof NumberSetting) return 32f;
        if (s instanceof ModeSetting) return 38f;
        if (s instanceof TextSetting) return 40f;
        return 22f;
    }

    private void drawPanel(DrawContext ctx, float px, float py, float a) {
        panelA.target = selected != null ? 1f : 0f;
        float pv = panelA.update();
        float pa = pv * a;
        if (pa < 0.03f || shown == null) return;
        Module m = shown;

        float h = 36f + 32f;
        for (Setting<?> s : m.settings) h += rowH(s);
        py += (1f - pv) * 8f;

        Render2D.glow(ctx, px, py, PW, h, 12f, 16f, 0.18f * pa, Theme.accent(), Theme.accent2());
        Render2D.rect(ctx, px, py, PW, h, 12f, ColorUtil.alpha(BG_A, 0.95f * pa), ColorUtil.alpha(BG_B, 0.95f * pa));
        Render2D.ring(ctx, px, py, PW, h, 12f, -1f, 0f, 0.08f * pa, 0.08f * pa, WHITE, WHITE);
        Render2D.text(ctx, fit(Lang.tr(m.name), PW - 24f), px + 12f, py + 11f, ColorUtil.alpha(Theme.TEXT, pa));
        Render2D.rect(ctx, px + 12f, py + 24f, PW - 24f, 1f, 0f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));

        float sy = py + 33f;
        for (Setting<?> s : m.settings) {
            String label = fit(Lang.tr(s.name), PW - 24f - 40f);
            if (s instanceof NumberSetting ns) {
                Render2D.text(ctx, label, px + 12f, sy, ColorUtil.alpha(Theme.TEXT, pa));
                String val = ns.display();
                float vw = Render2D.width(val) + 8f;
                Render2D.rect(ctx, px + PW - 12f - vw, sy - 3f, vw, 12f, 4f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));
                Render2D.text(ctx, val, px + PW - 12f - vw + 4f, sy - 1f, ColorUtil.alpha(Theme.SUB, pa));
                slider(ctx, px + 12f, sy + 19f, PW - 24f, (float) ns.fraction(), pa, ns::setFraction, null);
            } else if (s instanceof BoolSetting bs) {
                Render2D.text(ctx, label, px + 12f, sy + 3f, ColorUtil.alpha(Theme.TEXT, pa));
                switchWidget(ctx, px + PW - 12f - 28f, sy + 1f, bs.anim.update(), pa);
                hitL(px + 12f, sy - 2f, PW - 24f, 20f, (x, y, b) -> bs.toggle());
            } else if (s instanceof ModeSetting ms) {
                Render2D.text(ctx, label, px + 12f, sy, ColorUtil.alpha(Theme.TEXT, pa));
                float bx = px + 12f, by = sy + 13f, bw = PW - 24f;
                Render2D.rect(ctx, bx, by, bw, 16f, 8f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));
                String cur = fit(Lang.tr(ms.current()), bw - 28f);
                Render2D.text(ctx, cur, bx + (bw - Render2D.width(cur)) / 2f, by + 4f, ColorUtil.alpha(Theme.TEXT, pa));
                Render2D.text(ctx, "<", bx + 6f, by + 4f, ColorUtil.alpha(Theme.SUB, pa));
                Render2D.text(ctx, ">", bx + bw - 12f, by + 4f, ColorUtil.alpha(Theme.SUB, pa));
                hit(bx, by, bw, 16f, (x, y, b) -> { if (b == 0) ms.next(); else if (b == 1) ms.prev(); });
            } else if (s instanceof TextSetting ts) {
                Render2D.text(ctx, label, px + 12f, sy, ColorUtil.alpha(Theme.TEXT, pa));
                textField(ctx, px + 12f, sy + 13f, PW - 24f, 18f, pa, ts, ts::get, ts::set, "");
            }
            sy += rowH(s);
        }

        // строка «Бинд»: ЛКМ — назначить клавишу, ПКМ — сбросить
        Render2D.rect(ctx, px + 12f, sy - 3f, PW - 24f, 1f, 0f, ColorUtil.alpha(WHITE, 0.08f * pa), ColorUtil.alpha(WHITE, 0.08f * pa));
        Render2D.text(ctx, Lang.ru ? "Бинд (клавиша)" : "Bind (key)", px + 12f, sy + 3f, ColorUtil.alpha(Theme.TEXT, pa));
        float bx = px + 12f, by = sy + 15f, bw = PW - 24f;
        boolean listening = bindingModule == m;
        Render2D.rect(ctx, bx, by, bw, 16f, 8f, ColorUtil.alpha(listening ? Theme.accent() : WHITE, listening ? 0.45f * pa : 0.08f * pa),
            ColorUtil.alpha(listening ? Theme.accent2() : WHITE, listening ? 0.45f * pa : 0.08f * pa));
        String bt = listening ? (Lang.ru ? "Нажми клавишу..." : "Press a key...") : (m.bind > 0 ? keyName(m.bind) : (Lang.ru ? "Нет" : "None"));
        Render2D.text(ctx, fit(bt, bw - 12f), bx + (bw - Math.min(Render2D.width(bt), bw - 12f)) / 2f, by + 4f, ColorUtil.alpha(Theme.TEXT, pa));
        hit(bx, by, bw, 16f, (x, y, b) -> { if (b == 0) bindingModule = m; else if (b == 1) { m.bind = -1; bindingModule = null; } });
    }

    private static String keyName(int code) {
        try { return net.minecraft.client.util.InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString(); }
        catch (Throwable t) { return String.valueOf(code); }
    }

    // ------------------------------------------------------------------ theme page
    private void drawTheme(DrawContext ctx, float cx, float cy, float cw, float a) {
        Render2D.text(ctx, Lang.ru ? "Цвет клиента" : "Accent color", cx + 4f, cy + 2f, ColorUtil.alpha(Theme.TEXT, a));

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

        Render2D.text(ctx, Lang.ru ? "Сдвиг градиента" : "Gradient shift", rx, cy + 82f, ColorUtil.alpha(Theme.TEXT, a));
        slider(ctx, rx, cy + 100f, rw, Theme.shift + 0.5f, a, t -> Theme.shift = (float) (t - 0.5), clip);

        Render2D.text(ctx, Lang.ru ? "Пресеты" : "Presets", rx, cy + 118f, ColorUtil.alpha(Theme.TEXT, a));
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

    // ------------------------------------------------------------------ configs page
    private void drawConfigs(DrawContext ctx, float cx, float cy, float cw, float ch, float a) {
        Render2D.text(ctx, Lang.ru ? "Имя конфига" : "Config name", cx + 4f, cy + 2f, ColorUtil.alpha(Theme.TEXT, a));
        float b1 = 62f, b2 = 88f;
        float fieldW = cw - 4f - b1 - b2 - 24f;
        textField(ctx, cx + 4f, cy + 14f, fieldW, 18f, a, "cfgname", () -> cfgName, v -> cfgName = v, Lang.ru ? "например: pvp" : "e.g. pvp");
        float bx2 = cx + cw - b2 - 12f, bx1 = bx2 - b1 - 4f;
        button(ctx, bx1, cy + 14f, b1, 18f, Lang.ru ? "Создать" : "Create", a, true, () -> {
            String n = ConfigManager.sanitize(cfgName);
            if (n.isEmpty()) { say(Lang.ru ? "Введи имя конфига" : "Enter a config name"); return; }
            boolean ok = ConfigManager.save(n);
            say(ok ? (Lang.ru ? "Сохранено: " : "Saved: ") + n : (Lang.ru ? "Ошибка сохранения" : "Save failed"));
            cfgName = "";
            refreshCfg();
        });
        button(ctx, bx2, cy + 14f, b2, 18f, Lang.ru ? "Из буфера" : "Paste code", a, false, () -> {
            String code = client == null ? "" : client.keyboard.getClipboard();
            String saved = ConfigManager.importCode(code, cfgName);
            say(saved != null ? (Lang.ru ? "Импортировано: " : "Imported: ") + saved : (Lang.ru ? "В буфере нет кода конфига" : "No config code in clipboard"));
            if (saved != null) cfgName = "";
            refreshCfg();
        });

        float top = cy + 42f, viewH = ch - 42f;
        float total = Math.max(0f, cfgList.size() * 30f - 4f);
        maxScroll = Math.max(0f, total - viewH);
        scrollTarget = MathHelper.clamp(scrollTarget, 0f, maxScroll);
        scrollAnim.target = scrollTarget;
        float sc = scrollAnim.update();

        if (cfgList.isEmpty()) {
            Render2D.text(ctx, Lang.ru ? "Конфигов пока нет. Введи имя и нажми «Создать»." : "No configs yet. Enter a name and press Create.",
                cx + 4f, top + 6f, ColorUtil.alpha(Theme.SUB, a));
        }
        for (int i = 0; i < cfgList.size(); i++) {
            final String name = cfgList.get(i);
            float y = top - sc + i * 30f;
            if (y + 26f < top || y > top + viewH) continue;
            Render2D.rect(ctx, cx + 4f, y, cw - 16f, 26f, 8f, ColorUtil.alpha(CARD, 0.95f * a), ColorUtil.alpha(CARD, 0.95f * a));
            Render2D.ring(ctx, cx + 4f, y, cw - 16f, 26f, 8f, -1f, 0f, 0.07f * a, 0.07f * a, WHITE, WHITE);
            Render2D.text(ctx, fit(name, cw - 16f - 190f), cx + 14f, y + 9f, ColorUtil.alpha(Theme.TEXT, a));
            float rx = cx + 4f + cw - 16f - 6f;
            button(ctx, rx - 24f, y + 4f, 24f, 18f, "X", a, false, () -> {
                ConfigManager.delete(name); refreshCfg(); say((Lang.ru ? "Удалён: " : "Deleted: ") + name);
            });
            button(ctx, rx - 24f - 4f - 40f, y + 4f, 40f, 18f, Lang.ru ? "Код" : "Code", a, false, () -> {
                String code = ConfigManager.exportCode(name);
                if (code == null || client == null) { say(Lang.ru ? "Ошибка" : "Error"); return; }
                client.keyboard.setClipboard(code);
                say(Lang.ru ? "Код скопирован — отправь его другу" : "Code copied — send it to a friend");
            });
            button(ctx, rx - 24f - 4f - 40f - 4f - 44f, y + 4f, 44f, 18f, Lang.ru ? "Сохр." : "Save", a, false, () ->
                say(ConfigManager.save(name) ? (Lang.ru ? "Сохранено: " : "Saved: ") + name : (Lang.ru ? "Ошибка" : "Error")));
            button(ctx, rx - 24f - 4f - 40f - 4f - 44f - 4f - 44f, y + 4f, 44f, 18f, Lang.ru ? "Загр." : "Load", a, true, () ->
                say(ConfigManager.load(name) ? (Lang.ru ? "Загружено: " : "Loaded: ") + name : (Lang.ru ? "Ошибка загрузки" : "Load failed")));
        }
        scrollbar(ctx, cx, top, cw, viewH, sc, a);
    }

    // ------------------------------------------------------------------ Gemini page
    private void sendAi() {
        String q = aiInput.trim();
        if (q.isEmpty() || GeminiClient.busy || !GeminiClient.hasKey()) return;
        aiInput = "";
        GeminiClient.ask(q, null);
        aiStick = true;
    }

    private List<String> wrap(String text, float maxW) {
        List<String> out = new ArrayList<>();
        for (String para : text.split("\\n")) {
            StringBuilder line = new StringBuilder();
            for (String word : para.split(" ")) {
                String test = line.length() == 0 ? word : line + " " + word;
                if (Render2D.width(test) <= maxW) { line = new StringBuilder(test); continue; }
                if (line.length() > 0) out.add(line.toString());
                String w = word;
                while (Render2D.width(w) > maxW && w.length() > 1) { // слишком длинное слово — режем
                    int k = w.length();
                    while (k > 1 && Render2D.width(w.substring(0, k)) > maxW) k--;
                    out.add(w.substring(0, k));
                    w = w.substring(k);
                }
                line = new StringBuilder(w);
            }
            out.add(line.toString());
        }
        return out;
    }

    private void drawAi(DrawContext ctx, float cx, float cy, float cw, float ch, float a) {
        GeminiClient.ensureLoaded();
        boolean setup = !GeminiClient.hasKey() || aiSetup;
        Render2D.sparkle(ctx, cx + 12f, cy + 8f, 7f, a);
        Render2D.gradientText(ctx, "Gemini", cx + 26f, cy + 4f, a);

        if (setup) {
            float y = cy + 28f;
            String[] lines = Lang.ru
                ? new String[]{"Для Gemini нужен бесплатный API-ключ:", "1. Открой aistudio.google.com и нажми Get API key", "2. Скопируй ключ и вставь сюда (Ctrl+V)"}
                : new String[]{"Gemini needs a free API key:", "1. Open aistudio.google.com and press Get API key", "2. Copy the key and paste it here (Ctrl+V)"};
            for (String l : lines) { Render2D.text(ctx, l, cx + 6f, y, ColorUtil.alpha(Theme.TEXT, a)); y += 12f; }
            y += 6f;
            Render2D.text(ctx, Lang.ru ? "API-ключ" : "API key", cx + 6f, y, ColorUtil.alpha(Theme.SUB, a));
            textField(ctx, cx + 6f, y + 11f, cw - 20f, 18f, a, AI_KEY, () -> GeminiClient.key, v -> { GeminiClient.key = v.trim(); GeminiClient.save(); }, "AIza...");
            y += 36f;
            Render2D.text(ctx, Lang.ru ? "Модель" : "Model", cx + 6f, y, ColorUtil.alpha(Theme.SUB, a));
            textField(ctx, cx + 6f, y + 11f, cw - 20f, 18f, a, AI_MODEL, () -> GeminiClient.model, v -> { GeminiClient.model = v.trim(); GeminiClient.save(); }, "gemini-3.5-flash");
            y += 38f;
            if (GeminiClient.hasKey()) button(ctx, cx + 6f, y, 90f, 18f, Lang.ru ? "Готово" : "Done", a, true, () -> aiSetup = false);
            Render2D.text(ctx, fit(Lang.ru ? "Ключ хранится только у тебя: config/bloodvisual/gemini.json. Не передавай его другим." : "The key is stored locally only. Never share it.", cw - 12f),
                cx + 6f, cy + ch - 12f, ColorUtil.alpha(Theme.SUB, 0.8f * a));
            return;
        }

        // кнопки шапки
        button(ctx, cx + cw - 12f - 56f - 4f - 62f, cy + 1f, 62f, 16f, Lang.ru ? "Очистить" : "Clear", a, false, GeminiClient::clearChat);
        button(ctx, cx + cw - 12f - 56f, cy + 1f, 56f, 16f, Lang.ru ? "Ключ" : "Key", a, false, () -> aiSetup = true);

        float top = cy + 22f, bottom = cy + ch - 28f, viewH = bottom - top;
        List<GeminiClient.Msg> msgs;
        synchronized (GeminiClient.chat) { msgs = new ArrayList<>(GeminiClient.chat); }
        if (msgs.size() != aiLastCount) { aiLastCount = msgs.size(); aiStick = true; }

        float maxBubble = (cw - 20f) * 0.82f;
        List<List<String>> wrapped = new ArrayList<>();
        float total = 0f;
        for (GeminiClient.Msg m : msgs) {
            List<String> w = wrap(m.text(), maxBubble - 16f);
            wrapped.add(w);
            total += w.size() * 11f + 14f + 6f;
        }
        if (GeminiClient.busy) total += 26f;
        if (msgs.isEmpty() && !GeminiClient.busy) {
            Render2D.text(ctx, Lang.ru ? "Спроси что-нибудь — напиши внизу и нажми Enter." : "Ask anything — type below and press Enter.", cx + 8f, top + 8f, ColorUtil.alpha(Theme.SUB, a));
        }
        maxScroll = Math.max(0f, total - viewH);
        if (aiStick) { scrollTarget = maxScroll; aiStick = false; }
        scrollTarget = MathHelper.clamp(scrollTarget, 0f, maxScroll);
        scrollAnim.target = scrollTarget;
        float sc = scrollAnim.update();

        ctx.enableScissor((int) cx, (int) top, (int) (cx + cw), (int) bottom);
        float y = top - sc;
        for (int i = 0; i < msgs.size(); i++) {
            GeminiClient.Msg m = msgs.get(i);
            List<String> lines = wrapped.get(i);
            float bw = 0f;
            for (String l : lines) bw = Math.max(bw, Render2D.width(l));
            bw += 16f;
            float bh = lines.size() * 11f + 10f;
            float bx = m.user() ? cx + cw - 14f - bw : cx + 4f;
            if (y + bh >= top && y <= bottom) {
                if (m.user()) {
                    Render2D.rect(ctx, bx, y, bw, bh, 9f, ColorUtil.alpha(Theme.accent(), 0.55f * a), ColorUtil.alpha(Theme.accent2(), 0.55f * a));
                } else {
                    Render2D.rect(ctx, bx, y, bw, bh, 9f, ColorUtil.alpha(CARD, 0.95f * a), ColorUtil.alpha(CARD, 0.95f * a));
                    Render2D.ring(ctx, bx, y, bw, bh, 9f, -1f, 0f, 0.1f * a, 0.1f * a, WHITE, WHITE);
                }
                for (int k = 0; k < lines.size(); k++) {
                    Render2D.text(ctx, lines.get(k), bx + 8f, y + 5f + k * 11f, ColorUtil.alpha(m.error() ? 0xFFFF8A8A : Theme.TEXT, a));
                }
            }
            y += bh + 6f;
        }
        if (GeminiClient.busy) {
            int dots = (int) ((System.currentTimeMillis() / 350) % 4);
            Render2D.text(ctx, "Gemini" + ".".repeat(dots), cx + 8f, y + 4f, ColorUtil.alpha(Theme.SUB, a));
        }
        ctx.disableScissor();

        // ввод
        float iy = cy + ch - 22f, bw2 = 84f;
        textField(ctx, cx + 4f, iy, cw - 4f - bw2 - 18f, 18f, a, AI_INPUT, () -> aiInput, v -> aiInput = v, Lang.ru ? "Спроси Gemini..." : "Ask Gemini...");
        button(ctx, cx + cw - bw2 - 12f, iy, bw2, 18f, GeminiClient.busy ? "..." : (Lang.ru ? "Отправить" : "Send"), a, true, this::sendAi);
    }

    // ------------------------------------------------------------------ about page
    private void drawAbout(DrawContext ctx, float cx, float cy, float cw, float a) {
        float mid = cx + cw / 2f;
        Render2D.drop(ctx, mid, cy + 30f, 16f, a);
        String t = "Blood Visual";
        Render2D.gradientText(ctx, t, mid - Render2D.width(t) / 2f, cy + 62f, a);
        centered(ctx, "v1.1.0  |  Fabric 1.21.4", mid, cy + 74f, Theme.SUB, a);
        centered(ctx, Lang.ru ? "Right Shift — меню   |   B — анимации   |   чат — двигать интерфейс" : "Right Shift — menu  |  B — animations  |  chat — move HUD", mid, cy + 92f, Theme.TEXT, a);
        centered(ctx, Lang.ru ? ".gps add / .friend add / .cfg export  (.help — список)" : ".gps add / .friend add / .cfg export  (.help — list)", mid, cy + 104f, Theme.SUB, a);

        Render2D.text(ctx, Lang.ru ? "Диагностика хуков (✓ сработал, — ещё не вызывался):" : "Hook diagnostics (✓ fired, — not yet):", cx + 8f, cy + 124f, ColorUtil.alpha(Theme.TEXT, a));
        String[][] rows = {
            {Lang.ru ? "Рука (Custom Hand)" : "Hand (Custom Hand)", mark(HookStatus.hand)},
            {Lang.ru ? "Взмах (Swing)" : "Swing", mark(HookStatus.swing)},
            {Lang.ru ? "Анимации: тело" : "Animations: body", mark(HookStatus.emoteBiped)},
            {Lang.ru ? "Анимации: игрок" : "Animations: player", mark(HookStatus.emotePlayer)},
            {Lang.ru ? "Аспект (Aspect Ratio)" : "Aspect Ratio", mark(HookStatus.aspect)},
            {Lang.ru ? "Небо / облака / туман" : "Sky / clouds / fog", mark(HookStatus.sky) + " " + mark(HookStatus.clouds) + " " + mark(HookStatus.fog)},
            {Lang.ru ? "Физика предметов" : "Item Physics", mark(HookStatus.itemPhysics)}
        };
        for (int i = 0; i < rows.length; i++) {
            float col = i < 4 ? 0f : 1f;
            float x = cx + 8f + col * (cw / 2f), y = cy + 138f + (i % 4) * 12f;
            Render2D.text(ctx, rows[i][0], x, y, ColorUtil.alpha(Theme.SUB, a));
            Render2D.text(ctx, rows[i][1], x + cw / 2f - 70f, y, ColorUtil.alpha(rows[i][1].contains("✓") ? 0xFF6BFF8F : 0xFFFF6B6B, a));
        }
    }

    private static String mark(boolean b) { return b ? "✓" : "—"; }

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

    private void button(DrawContext ctx, float x, float y, float w, float h, String label, float a, boolean accent, Runnable action) {
        boolean over = mouseXs >= x && mouseXs <= x + w && mouseYs >= y && mouseYs <= y + h;
        int c1 = accent ? ColorUtil.alpha(Theme.accent(), over ? 0.9f : 0.6f) : ColorUtil.alpha(WHITE, over ? 0.16f : 0.09f);
        int c2 = accent ? ColorUtil.alpha(Theme.accent2(), over ? 0.9f : 0.6f) : c1;
        Render2D.rect(ctx, x, y, w, h, h / 2f, ColorUtil.alpha(c1, a), ColorUtil.alpha(c2, a));
        Render2D.text(ctx, label, x + (w - Render2D.width(label)) / 2f, y + (h - 8f) / 2f, ColorUtil.alpha(Theme.TEXT, a));
        hit(x, y, w, h, (mx, my, b) -> { if (b == 0) action.run(); });
    }

    private void textField(DrawContext ctx, float x, float y, float w, float h, float a, Object key,
                           Supplier<String> get, Consumer<String> set, String placeholder) {
        boolean focused = focusKey == key;
        Render2D.rect(ctx, x, y, w, h, 6f, ColorUtil.alpha(0xFF0F0F13, 0.9f * a), ColorUtil.alpha(0xFF0F0F13, 0.9f * a));
        if (focused) Render2D.border(ctx, x, y, w, h, 6f, 0.9f * a);
        else Render2D.ring(ctx, x, y, w, h, 6f, -1f, 0f, 0.10f * a, 0.10f * a, WHITE, WHITE);
        String txt = AI_KEY.equals(key) ? "*".repeat(get.get().length()) : get.get();
        String shownTxt = txt;
        float maxW = w - 12f;
        while (shownTxt.length() > 1 && Render2D.width(shownTxt + "|") > maxW) shownTxt = shownTxt.substring(1);
        float ty = y + (h - 8f) / 2f;
        if (txt.isEmpty() && !focused) {
            Render2D.text(ctx, placeholder, x + 6f, ty, ColorUtil.alpha(Theme.SUB, 0.6f * a));
        } else {
            Render2D.text(ctx, shownTxt, x + 6f, ty, ColorUtil.alpha(Theme.TEXT, a));
            if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
                Render2D.text(ctx, "|", x + 6f + Render2D.width(shownTxt), ty, ColorUtil.alpha(Theme.TEXT, a));
            }
        }
        hit(x, y, w, h, (mx, my, b) -> {
            if (b != 0) return;
            focusKey = key; focusGet = get; focusSet = set;
        });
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
            focusKey = null; // клик мимо поля ввода снимает фокус; само поле выставит его заново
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
        if (page == 0 || page == 2 || page == 4) scrollTarget = MathHelper.clamp(scrollTarget - (float) vertical * 28f, 0f, maxScroll);
        return true;
    }

    @Override
    public boolean charTyped(char chr, int modifiers) {
        if (focusKey != null && chr >= 32 && chr != 127 && focusGet.get().length() < (AI_INPUT.equals(focusKey) ? 400 : 120)) {
            focusSet.accept(focusGet.get() + chr);
            return true;
        }
        return super.charTyped(chr, modifiers);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingModule != null) { // ждём клавишу для бинда
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE || keyCode == GLFW.GLFW_KEY_DELETE) bindingModule.bind = -1;
            else if (keyCode != GLFW.GLFW_KEY_ESCAPE) bindingModule.bind = keyCode;
            bindingModule = null;
            return true;
        }
        if (focusKey != null) {
            String cur = focusGet.get();
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE) {
                if (!cur.isEmpty()) focusSet.accept(cur.substring(0, cur.length() - 1));
            } else if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && AI_INPUT.equals(focusKey)) {
                sendAi();
            } else if (keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER || keyCode == GLFW.GLFW_KEY_ESCAPE) {
                focusKey = null;
            } else if (hasControlDown() && keyCode == GLFW.GLFW_KEY_V && client != null) {
                String clip = client.keyboard.getClipboard();
                if (clip != null) {
                    String add = clip.replaceAll("[\\r\\n]", "");
                    int lim = AI_INPUT.equals(focusKey) ? 400 : 120;
                    focusSet.accept((cur + add).substring(0, Math.min(lim, (cur + add).length())));
                }
            }
            return true; // пока печатаем, Right Shift и т.д. меню не закрывают
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE || openKey.matchesKey(keyCode, scanCode)) {
            closing = true;
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}
