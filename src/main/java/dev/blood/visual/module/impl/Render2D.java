package dev.blood.visual.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;

/**
 * 2D-примитивы: скруглённые прямоугольники с градиентом, свечение, обводка, текст.
 * ВСЁ, что зависит от версии рендер-API (шейдер/буферы), сосредоточено здесь и в Render3D.
 */
public final class Render2D {
    private static final int SEG = 8; // сегментов на скруглённый угол

    private Render2D() {}

    // ---------- служебное ----------
    private static float[] perimeter(float x, float y, float w, float h, float r) {
        w = Math.max(0f, w);
        h = Math.max(0f, h);
        r = Math.max(0f, Math.min(r, Math.min(w, h) / 2f));
        float[] p = new float[(SEG + 1) * 4 * 2];
        float[][] corners = {
            {x + r, y + r, 180f}, {x + w - r, y + r, 270f},
            {x + w - r, y + h - r, 0f}, {x + r, y + h - r, 90f}
        };
        int k = 0;
        for (float[] c : corners) {
            for (int i = 0; i <= SEG; i++) {
                double a = Math.toRadians(c[2] + 90.0 * i / SEG);
                p[k++] = c[0] + (float) Math.cos(a) * r;
                p[k++] = c[1] + (float) Math.sin(a) * r;
            }
        }
        return p;
    }

    private static void begin(DrawContext ctx) {
        ctx.draw(); // сбросить отложенный текст/fill, чтобы порядок слоёв сохранился
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
    }

    private static void flush(BufferBuilder b) {
        BuiltBuffer built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
    }

    private static float tOf(float px, float py, float x, float y, float w, float h) {
        float tx = w <= 0f ? 0f : (px - x) / w;
        float ty = h <= 0f ? 0f : (py - y) / h;
        return Math.max(0f, Math.min(1f, (tx + ty) * 0.5f));
    }

    private static int gc(int ca, int cb, float t, float a) {
        return ColorUtil.alpha(ColorUtil.lerp(ca, cb, t), a);
    }

    // ---------- фигуры ----------
    /** Скруглённый прямоугольник с диагональным градиентом c1 -> c2. */
    public static void rect(DrawContext ctx, float x, float y, float w, float h, float r, int c1, int c2) {
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float[] p = perimeter(x, y, w, h, r);
        int n = p.length / 2;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b.vertex(m, x + w / 2f, y + h / 2f, 0f).color(ColorUtil.lerp(c1, c2, 0.5f));
        for (int i = 0; i <= n; i++) {
            int k = (i % n) * 2;
            b.vertex(m, p[k], p[k + 1], 0f).color(ColorUtil.lerp(c1, c2, tOf(p[k], p[k + 1], x, y, w, h)));
        }
        flush(b);
    }

    /** Кольцо между контурами, смещёнными на e0 и e1 (px), с альфой a0 -> a1 и градиентом ca -> cb. */
    public static void ring(DrawContext ctx, float x, float y, float w, float h, float r,
                            float e0, float e1, float a0, float a1, int ca, int cb) {
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float[] p0 = perimeter(x - e0, y - e0, w + 2 * e0, h + 2 * e0, r + e0);
        float[] p1 = perimeter(x - e1, y - e1, w + 2 * e1, h + 2 * e1, r + e1);
        int n = p0.length / 2;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_STRIP, VertexFormats.POSITION_COLOR);
        for (int i = 0; i <= n; i++) {
            int k = (i % n) * 2;
            b.vertex(m, p0[k], p0[k + 1], 0f).color(gc(ca, cb, tOf(p0[k], p0[k + 1], x, y, w, h), a0));
            b.vertex(m, p1[k], p1[k + 1], 0f).color(gc(ca, cb, tOf(p1[k], p1[k + 1], x, y, w, h), a1));
        }
        flush(b);
    }

    /** Мягкое неоновое свечение вокруг прямоугольника (два кольца ≈ экспоненциальный спад). */
    public static void glow(DrawContext ctx, float x, float y, float w, float h, float r, float size,
                            float alpha, int ca, int cb) {
        if (alpha <= 0.004f) return;
        float mid = size * 0.35f;
        ring(ctx, x, y, w, h, r, 0f, mid, alpha, alpha * 0.38f, ca, cb);
        ring(ctx, x, y, w, h, r, mid, size, alpha * 0.38f, 0f, ca, cb);
    }

    /** Тонкая внутренняя обводка акцентным градиентом. */
    public static void border(DrawContext ctx, float x, float y, float w, float h, float r, float alpha) {
        ring(ctx, x, y, w, h, r, -1f, 0f, alpha, alpha, Theme.accent(), Theme.accent2());
    }

    /** Прямоугольник с разными цветами в 4 углах (для color picker). */
    public static void quad4(DrawContext ctx, float x, float y, float w, float h, int tl, int tr, int br, int bl) {
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        b.vertex(m, x, y, 0f).color(tl);
        b.vertex(m, x, y + h, 0f).color(bl);
        b.vertex(m, x + w, y + h, 0f).color(br);
        b.vertex(m, x + w, y, 0f).color(tr);
        flush(b);
    }

    /** Логотип Blood Visual: капля крови с мягким красным ореолом. cx,cy — центр, r — радиус круглой части. */
    public static void drop(DrawContext ctx, float cx, float cy, float r, float alpha) {
        float cc = cy + 0.35f * r; // центр круглой части (вся капля центрируется по cy)
        float tipY = cc - 1.7f * r;

        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder halo = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        halo.vertex(m, cx, cy, 0f).color(ColorUtil.alpha(0xFFFF3B50, 0.38f * alpha));
        for (int i = 0; i <= 24; i++) {
            double a = i * Math.PI * 2 / 24;
            halo.vertex(m, cx + (float) Math.cos(a) * r * 2.4f, cy + (float) Math.sin(a) * r * 2.4f, 0f)
                .color(ColorUtil.alpha(0xFFFF3B50, 0f));
        }
        flush(halo);

        begin(ctx);
        int top = 0xFFFF6B7A, bottom = 0xFFB3122B;
        double phi = Math.acos(1.0 / 1.7);
        double start = -Math.PI / 2 + phi, span = Math.PI * 2 - 2 * phi;
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b.vertex(m, cx, cc, 0f).color(ColorUtil.alpha(ColorUtil.lerp(top, bottom, 0.6f), alpha));
        float x0 = 0f, y0 = 0f;
        for (int i = 0; i <= 28; i++) {
            double a = start + span * i / 28;
            float px = cx + (float) Math.cos(a) * r, py = cc + (float) Math.sin(a) * r;
            if (i == 0) { x0 = px; y0 = py; }
            b.vertex(m, px, py, 0f).color(ColorUtil.alpha(ColorUtil.lerp(top, bottom, (py - tipY) / (2.7f * r)), alpha));
        }
        b.vertex(m, cx, tipY, 0f).color(ColorUtil.alpha(top, alpha));
        b.vertex(m, x0, y0, 0f).color(ColorUtil.alpha(ColorUtil.lerp(top, bottom, (y0 - tipY) / (2.7f * r)), alpha));
        flush(b);

        int hl = ColorUtil.alpha(0xFFFFFFFF, 0.38f * alpha);
        rect(ctx, cx - 0.55f * r, cc - 0.40f * r, 0.42f * r, 0.42f * r, 0.21f * r, hl, hl);
    }

    /** Мягкое радиальное пятно света (центр — alpha, край — прозрачный). */
    public static void radial(DrawContext ctx, float cx, float cy, float r, int color, float alpha) {
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b.vertex(m, cx, cy, 0f).color(ColorUtil.alpha(color, alpha));
        for (int i = 0; i <= 32; i++) {
            double a = i * Math.PI * 2 / 32;
            b.vertex(m, cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r, 0f).color(ColorUtil.alpha(color, 0f));
        }
        flush(b);
    }

    /** Стрелка-указатель (для GPS). angle — поворот по часовой стрелке в радианах, 0 = вверх. */
    public static void arrow(DrawContext ctx, float cx, float cy, float s, float angle, int color) {
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float[][] pts = {{0f, -s}, {0.65f * s, 0.75f * s}, {0f, 0.35f * s}, {-0.65f * s, 0.75f * s}};
        float c = (float) Math.cos(angle), sn = (float) Math.sin(angle);
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b.vertex(m, cx + (0f * c - 0.1f * s * sn), cy + (0f * sn + 0.1f * s * c), 0f).color(color);
        for (int i = 0; i <= 4; i++) {
            float[] p = pts[i % 4];
            b.vertex(m, cx + p[0] * c - p[1] * sn, cy + p[0] * sn + p[1] * c, 0f).color(color);
        }
        flush(b);
    }

    /** Искра Gemini: четырёхлучевая звезда с градиентом синий -> фиолетовый -> розовый. */
    public static void sparkle(DrawContext ctx, float cx, float cy, float r, float alpha) {
        radial(ctx, cx, cy, r * 2.4f, 0xFF8AB4F8, 0.22f * alpha);
        begin(ctx);
        Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
        float[][] pts = {{0f, -1f}, {0.2f, -0.2f}, {1f, 0f}, {0.2f, 0.2f}, {0f, 1f}, {-0.2f, 0.2f}, {-1f, 0f}, {-0.2f, -0.2f}};
        BufferBuilder b = Tessellator.getInstance().begin(VertexFormat.DrawMode.TRIANGLE_FAN, VertexFormats.POSITION_COLOR);
        b.vertex(m, cx, cy, 0f).color(ColorUtil.alpha(0xFFB9A4F0, alpha));
        for (int i = 0; i <= 8; i++) {
            float[] p = pts[i % 8];
            float t = (p[1] + 1f) / 2f; // сверху синий, снизу розовый
            int col = t < 0.5f ? ColorUtil.lerp(0xFF4285F4, 0xFF9B72CB, t * 2f) : ColorUtil.lerp(0xFF9B72CB, 0xFFD96570, (t - 0.5f) * 2f);
            b.vertex(m, cx + p[0] * r, cy + p[1] * r, 0f).color(ColorUtil.alpha(col, alpha));
        }
        flush(b);
    }

    // ---------- текст ----------
    public static int width(String s) {
        return MinecraftClient.getInstance().textRenderer.getWidth(s);
    }

    public static void text(DrawContext ctx, String s, float x, float y, int color) {
        // у ванильного TextRenderer альфа < ~4 превращается в непрозрачный цвет, поэтому отсекаем
        if (((color >>> 24) & 255) < 12) return;
        ctx.drawText(MinecraftClient.getInstance().textRenderer, s, Math.round(x), Math.round(y), color, false);
    }

    public static void gradientText(DrawContext ctx, String s, float x, float y, float alpha) {
        float cx = x;
        int n = s.length();
        for (int i = 0; i < n; i++) {
            String ch = String.valueOf(s.charAt(i));
            int col = ColorUtil.alpha(Theme.gradient(n <= 1 ? 0f : i / (float) (n - 1)), alpha);
            text(ctx, ch, cx, y, col);
            cx += width(ch);
        }
    }
}
