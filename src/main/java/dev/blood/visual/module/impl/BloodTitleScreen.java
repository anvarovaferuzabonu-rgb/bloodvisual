package dev.blood.visual.gui;

import dev.blood.visual.BloodVisual;
import dev.blood.visual.render.Render2D;
import dev.blood.visual.render.Theme;
import dev.blood.visual.util.Anim;
import dev.blood.visual.util.ColorUtil;
import dev.blood.visual.util.Lang;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Красное главное меню Blood Visual: капли, свечение, логотип и скруглённые кнопки. */
public final class BloodTitleScreen extends Screen {
    private static final class Drip { float x, y, v, r, a; }

    private final List<Drip> drips = new ArrayList<>();
    private final Random rnd = new Random();
    private final float[] hover = new float[6];
    private final Anim.Smooth intro = new Anim.Smooth(0f, 3f);
    private long last = System.nanoTime();
    private float time;

    public BloodTitleScreen() { super(Text.literal("Blood Visual")); }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean shouldPause() { return false; }

    private float[] btn(int i) {
        float cx = width / 2f, y0 = height / 2f - 14f;
        if (i < 4) return new float[]{cx - 115f, y0 + i * 31f, 230f, 25f};
        return new float[]{cx - 115f + (i - 4) * 121f, y0 + 4 * 31f + 8f, 109f, 22f};
    }

    private String label(int i) {
        boolean ru = Lang.ru;
        return switch (i) {
            case 0 -> ru ? "Одиночная игра" : "Singleplayer";
            case 1 -> ru ? "Сетевая игра" : "Multiplayer";
            case 2 -> "Alt Manager";
            case 3 -> ru ? "Меню Blood Visual" : "Blood Visual menu";
            case 4 -> ru ? "Настройки" : "Options";
            default -> ru ? "Выход" : "Quit";
        };
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.1f, (now - last) / 1e9f);
        last = now;
        time += dt;
        intro.target = 1f;
        float a = MathHelper.clamp(intro.update(), 0f, 1f);
        float w = width, h = height;

        // фон: тёмно-красный градиент + свечение
        int top = 0xFF1A0306, bot = 0xFF5A0912;
        Render2D.quad4(ctx, 0, 0, w, h, top, top, bot, bot);
        Render2D.radial(ctx, w * 0.5f, h * 0.30f, h * 0.85f, 0xFFD3162B, 0.38f);
        Render2D.radial(ctx, w * 0.12f, h * 0.95f, h * 0.60f, 0xFF8A0A18, 0.40f);
        Render2D.radial(ctx, w * 0.90f, h * 0.10f, h * 0.55f, 0xFF8A0A18, 0.30f);

        // капли
        while (drips.size() < 36) {
            Drip d = new Drip();
            d.x = rnd.nextFloat() * w; d.y = rnd.nextFloat() * h; d.v = 14f + rnd.nextFloat() * 40f;
            d.r = 1.4f + rnd.nextFloat() * 2.4f; d.a = 0.18f + rnd.nextFloat() * 0.35f;
            drips.add(d);
        }
        for (Drip d : drips) {
            d.y += d.v * dt;
            if (d.y > h + 10f) { d.y = -10f; d.x = rnd.nextFloat() * w; }
            Render2D.drop(ctx, d.x, d.y, d.r, d.a * a);
        }

        // виньетка
        float e = Math.min(w, h) * 0.38f;
        int edge = ColorUtil.alpha(0xFF000000, 0.60f), none = ColorUtil.alpha(0xFF000000, 0f);
        Render2D.quad4(ctx, 0, 0, w, e, edge, edge, none, none);
        Render2D.quad4(ctx, 0, h - e, w, e, none, none, edge, edge);
        Render2D.quad4(ctx, 0, 0, e, h, edge, none, none, edge);
        Render2D.quad4(ctx, w - e, 0, e, h, none, edge, edge, none);

        // заголовок: логотип + название
        String title = "Blood Visual";
        float scale = 3f;
        float tw = Render2D.width(title) * scale;
        float totalW = 54f + tw;
        float tx = (w - totalW) / 2f, ty = h / 2f - 92f + (1f - Anim.easeOutCubic(a)) * -14f;
        float pulse = 1f + 0.05f * (float) Math.sin(time * 2.2);
        Render2D.drop(ctx, tx + 20f, ty + 14f, 15f * pulse, a);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(tx + 54f, ty, 0f);
        ctx.getMatrices().scale(scale, scale, 1f);
        Render2D.gradientText(ctx, title, 0f, 0f, a);
        ctx.getMatrices().pop();
        ctx.draw();
        String sub = Lang.ru ? "визуальный клиент для Minecraft" : "visual client for Minecraft";
        Render2D.text(ctx, sub, (w - Render2D.width(sub)) / 2f, ty + 34f, ColorUtil.alpha(0xFFFFB4BC, 0.8f * a));

        // кнопки
        for (int i = 0; i < 6; i++) {
            float[] c = btn(i);
            c[1] += (1f - Anim.easeOutCubic(a)) * 14f;
            boolean over = mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3];
            hover[i] += ((over ? 1f : 0f) - hover[i]) * (1f - (float) Math.exp(-14f * dt));
            float hv = hover[i];
            boolean accent = i == 3;
            int base = accent ? Theme.accent() : 0xFF1C0A0E;
            int base2 = accent ? Theme.accent2() : 0xFF140609;
            int c1 = ColorUtil.lerp(ColorUtil.alpha(base, accent ? 0.75f : 0.72f), ColorUtil.alpha(Theme.accent(), 0.85f), hv * (accent ? 0.4f : 0.7f));
            int c2 = ColorUtil.lerp(ColorUtil.alpha(base2, accent ? 0.75f : 0.72f), ColorUtil.alpha(Theme.accent2(), 0.85f), hv * (accent ? 0.4f : 0.7f));
            if (hv > 0.02f) Render2D.glow(ctx, c[0], c[1], c[2], c[3], 9f, 12f, 0.35f * hv * a, Theme.accent(), Theme.accent2());
            Render2D.rect(ctx, c[0], c[1], c[2], c[3], 9f, ColorUtil.alpha(c1, a), ColorUtil.alpha(c2, a));
            Render2D.ring(ctx, c[0], c[1], c[2], c[3], 9f, -1f, 0f, (0.10f + 0.4f * hv) * a, (0.10f + 0.4f * hv) * a, 0xFFFFFFFF, 0xFFFFFFFF);
            String l = label(i);
            Render2D.text(ctx, l, c[0] + (c[2] - Render2D.width(l)) / 2f, c[1] + (c[3] - 8f) / 2f, ColorUtil.alpha(0xFFFFFFFF, a));
        }

        // подвал
        String name = client != null ? client.getSession().getUsername() : "";
        float nw = Render2D.width(name) + 16f;
        Render2D.rect(ctx, 14f, 12f, nw, 18f, 9f, ColorUtil.alpha(0xFF000000, 0.35f * a), ColorUtil.alpha(0xFF000000, 0.35f * a));
        Render2D.text(ctx, name, 22f, 17f, ColorUtil.alpha(0xFFFFFFFF, a));
        Render2D.text(ctx, "Blood Visual 1.0.0  |  Minecraft 1.21.4", 14f, h - 18f, ColorUtil.alpha(0xFFFFB4BC, 0.7f * a));
        String clock = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        Render2D.text(ctx, clock, w - 14f - Render2D.width(clock), h - 18f, ColorUtil.alpha(0xFFFFB4BC, 0.7f * a));
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && client != null) {
            for (int i = 0; i < 6; i++) {
                float[] c = btn(i);
                if (mx >= c[0] && mx <= c[0] + c[2] && my >= c[1] && my <= c[1] + c[3]) {
                    switch (i) {
                        case 0 -> client.setScreen(new SelectWorldScreen(this));
                        case 1 -> client.setScreen(new MultiplayerScreen(this));
                        case 2 -> client.setScreen(new AltManagerScreen(this));
                        case 3 -> client.setScreen(new ClickGuiScreen(BloodVisual.openGui, this));
                        case 4 -> client.setScreen(new OptionsScreen(this, client.options));
                        default -> client.scheduleStop();
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mx, my, button);
    }
}
