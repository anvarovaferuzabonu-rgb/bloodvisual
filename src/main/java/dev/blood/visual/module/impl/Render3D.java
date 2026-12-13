package dev.blood.visual.render;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.blood.visual.util.ColorUtil;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 3D-примитивы для мира. Все координаты передаются ОТНОСИТЕЛЬНО камеры.
 * Всё строится из QUADS (треугольники/веера — вырожденные квады), поэтому буфер один.
 */
public final class Render3D {
    private Render3D() {}

    public static BufferBuilder begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(ShaderProgramKeys.POSITION_COLOR);
        return Tessellator.getInstance().begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
    }

    public static void end(BufferBuilder b) {
        BuiltBuffer built = b.endNullable();
        if (built != null) BufferRenderer.drawWithGlobalProgram(built);
        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private static int arcColor(float angle, float phase, float alpha) {
        return ColorUtil.alpha(Theme.gradient(0.5f + 0.5f * (float) Math.sin(angle * 2f + phase)), alpha);
    }

    /** Горизонтальное кольцо rIn..rOut, альфа aIn..aOut, градиент бежит по окружности (phase). */
    public static void ring(BufferBuilder b, Matrix4f m, float cx, float cy, float cz,
                            float rIn, float rOut, int segs, float aIn, float aOut, float phase) {
        rIn = Math.max(0f, rIn);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            b.vertex(m, cx + c0 * rIn,  cy, cz + s0 * rIn).color(arcColor(a0, phase, aIn));
            b.vertex(m, cx + c0 * rOut, cy, cz + s0 * rOut).color(arcColor(a0, phase, aOut));
            b.vertex(m, cx + c1 * rOut, cy, cz + s1 * rOut).color(arcColor(a1, phase, aOut));
            b.vertex(m, cx + c1 * rIn,  cy, cz + s1 * rIn).color(arcColor(a1, phase, aIn));
        }
    }

    /** Конус (основание на высоте cy, вершина на cy+height). */
    public static void cone(BufferBuilder b, Matrix4f m, float cx, float cy, float cz, float radius,
                            float height, int segs, float aApex, float aRim, float phase) {
        int apex = ColorUtil.alpha(ColorUtil.lerp(Theme.accent(), 0xFFFFFFFF, 0.35f), aApex);
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (i * Math.PI * 2 / segs), a1 = (float) ((i + 1) * Math.PI * 2 / segs);
            b.vertex(m, cx, cy + height, cz).color(apex);
            b.vertex(m, cx + (float) Math.cos(a0) * radius, cy, cz + (float) Math.sin(a0) * radius).color(arcColor(a0, phase, aRim));
            b.vertex(m, cx + (float) Math.cos(a1) * radius, cy, cz + (float) Math.sin(a1) * radius).color(arcColor(a1, phase, aRim));
            b.vertex(m, cx, cy + height, cz).color(apex);
        }
    }

    private static void v(BufferBuilder b, Matrix4f m, Quaternionf cam, float x, float y, float z,
                          float ox, float oy, int color) {
        Vector3f t = new Vector3f(ox, oy, 0f).rotate(cam);
        b.vertex(m, x + t.x, y + t.y, z + t.z).color(color);
    }

    /** Вертикальный световой луч (GPS-метка): 4 грани с градиентом прозрачности снизу вверх. */
    public static void beam(BufferBuilder b, Matrix4f m, float cx, float cy, float cz, float hw, float height,
                            float aBottom, float aTop, float phase) {
        float[][] c = {{-hw, -hw}, {hw, -hw}, {hw, hw}, {-hw, hw}};
        for (int i = 0; i < 4; i++) {
            float[] p0 = c[i], p1 = c[(i + 1) % 4];
            int cb = ColorUtil.alpha(Theme.gradient(0.5f + 0.5f * (float) Math.sin(phase + i)), aBottom);
            int ct = ColorUtil.alpha(Theme.gradient(0.5f + 0.5f * (float) Math.sin(phase + i + 1.5f)), aTop);
            b.vertex(m, cx + p0[0], cy, cz + p0[1]).color(cb);
            b.vertex(m, cx + p1[0], cy, cz + p1[1]).color(cb);
            b.vertex(m, cx + p1[0], cy + height, cz + p1[1]).color(ct);
            b.vertex(m, cx + p0[0], cy + height, cz + p0[1]).color(ct);
        }
    }

    /** Параллелепипед: local — матрица положения (камера-относительные координаты), hx/hy/hz — полуразмеры. */
    public static void box(BufferBuilder b, Matrix4f m, Matrix4f local, float hx, float hy, float hz, int color, float alpha) {
        Vector3f[] c = new Vector3f[8];
        for (int i = 0; i < 8; i++) {
            c[i] = new Vector3f((i & 1) == 0 ? -hx : hx, (i & 2) == 0 ? -hy : hy, (i & 4) == 0 ? -hz : hz);
            local.transformPosition(c[i]);
        }
        int[][] faces = {{0, 2, 6, 4}, {1, 5, 7, 3}, {0, 4, 5, 1}, {2, 3, 7, 6}, {0, 1, 3, 2}, {4, 6, 7, 5}};
        float[] shade = {0.75f, 0.75f, 0.50f, 1.00f, 0.85f, 0.85f};
        for (int f = 0; f < 6; f++) {
            int col = ColorUtil.alpha(ColorUtil.shade(color, shade[f]), alpha);
            for (int k = 0; k < 4; k++) {
                Vector3f p = c[faces[f][k]];
                b.vertex(m, p.x, p.y, p.z).color(col);
            }
        }
    }

    /** Падающий листик-билборд (ромб), rot — поворот в плоскости камеры. */
    public static void leaf(BufferBuilder b, Matrix4f m, Quaternionf cam, float x, float y, float z,
                            float size, float rot, int color, float alpha) {
        float c = (float) Math.cos(rot), s = (float) Math.sin(rot);
        float[][] pts = {{0f, size * 1.3f}, {size * 0.65f, 0f}, {0f, -size * 1.3f}, {-size * 0.65f, 0f}};
        int[] cols = {
            ColorUtil.alpha(ColorUtil.lerp(color, 0xFFFFFFFF, 0.25f), alpha),
            ColorUtil.alpha(color, alpha),
            ColorUtil.alpha(ColorUtil.lerp(color, 0xFF000000, 0.30f), alpha),
            ColorUtil.alpha(color, alpha)
        };
        for (int i = 0; i < 4; i++) {
            float px = pts[i][0], py = pts[i][1];
            v(b, m, cam, x, y, z, px * c - py * s, px * s + py * c, cols[i]);
        }
    }

    /** Светящаяся 4-лучевая звезда-билборд (cam — вращение камеры). */
    public static void star(BufferBuilder b, Matrix4f m, Quaternionf cam, float x, float y, float z,
                            float size, float spin, int color, float alpha) {
        // мягкое гало
        int segs = 12;
        float gr = size * 2.8f;
        int gIn = ColorUtil.alpha(color, alpha * 0.32f), gOut = ColorUtil.alpha(color, 0f);
        for (int i = 0; i < segs; i++) {
            double a0 = i * Math.PI * 2 / segs, a1 = (i + 1) * Math.PI * 2 / segs;
            v(b, m, cam, x, y, z, 0f, 0f, gIn);
            v(b, m, cam, x, y, z, (float) Math.cos(a0) * gr, (float) Math.sin(a0) * gr, gOut);
            v(b, m, cam, x, y, z, (float) Math.cos(a1) * gr, (float) Math.sin(a1) * gr, gOut);
            v(b, m, cam, x, y, z, 0f, 0f, gIn);
        }
        // лучи
        int core = ColorUtil.alpha(ColorUtil.lerp(color, 0xFFFFFFFF, 0.75f), alpha);
        int tip = ColorUtil.alpha(color, alpha * 0.9f);
        float valley = size * 0.28f;
        for (int k = 0; k < 4; k++) {
            double ang = spin + k * Math.PI / 2;
            double va = ang - Math.PI / 4, vb = ang + Math.PI / 4;
            v(b, m, cam, x, y, z, 0f, 0f, core);
            v(b, m, cam, x, y, z, (float) Math.cos(va) * valley, (float) Math.sin(va) * valley, tip);
            v(b, m, cam, x, y, z, (float) Math.cos(ang) * size, (float) Math.sin(ang) * size, tip);
            v(b, m, cam, x, y, z, (float) Math.cos(vb) * valley, (float) Math.sin(vb) * valley, tip);
        }
    }
}
