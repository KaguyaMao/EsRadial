package org.esradial.es.client.ui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import org.esradial.es.util.UiMath;
import org.joml.Matrix4f;

/**
 * ES 系列统一高性能 2D GPU 绘图基元工具。
 *
 * <p>核心性能改进：</p>
 * <ul>
 *     <li>斜线采用单个旋转四边形提交至 {@link RenderType#gui()}，彻底替代最多 2048 次逐像素 {@code fill}；</li>
 *     <li>圆盘与环形采用单批顶点提交，彻底替代 {@code TacticalMapHUD} 每帧 1000+ 次 1×1 Quad 软件扫描；</li>
 *     <li>文本绘制仅在需要时裁剪，杜绝字符间距为 0 时的逐字符 {@code pushPose/drawString} 陷阱。</li>
 * </ul>
 */
public final class EsPaint {
    private EsPaint() { }

    /** 绘制带边框的标准面板。 */
    public static void panel(GuiGraphics graphics, int x, int y, int width, int height, int fillArgb, int borderArgb) {
        if (width <= 0 || height <= 0) {
            return;
        }
        graphics.fill(x, y, x + width, y + height, fillArgb);
        if (((borderArgb >>> 24) & 0xFF) > 0) {
            graphics.renderOutline(x, y, width, height, borderArgb);
        }
    }

    /**
     * 使用单个倾斜四边形绘制任意两点间线段（零逐像素循环）。
     */
    public static void line(GuiGraphics graphics, float x1, float y1, float x2, float y2,
                            float thickness, int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a == 0 || thickness <= 0.0f) {
            return;
        }
        float dx = x2 - x1;
        float dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 1e-4f) {
            return;
        }
        float nx = (-dy / len) * (thickness * 0.5f);
        float ny = (dx / len) * (thickness * 0.5f);

        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer vc = graphics.bufferSource().getBuffer(RenderType.gui());
        vc.vertex(pose, x1 + nx, y1 + ny, 0).color(r, g, b, a).endVertex();
        vc.vertex(pose, x1 - nx, y1 - ny, 0).color(r, g, b, a).endVertex();
        vc.vertex(pose, x2 - nx, y2 - ny, 0).color(r, g, b, a).endVertex();
        vc.vertex(pose, x2 + nx, y2 + ny, 0).color(r, g, b, a).endVertex();
    }

    /**
     * 通过单批退化四边形（GPU 三角扇等效）填充实心圆盘，替代 CPU 逐行扫描。
     */
    public static void filledCircle(GuiGraphics graphics, float cx, float cy, float radius, int segments, int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a == 0 || radius <= 0.0f) {
            return;
        }
        int segs = UiMath.clamp(segments, 12, 128);
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer vc = graphics.bufferSource().getBuffer(RenderType.gui());
        double step = (Math.PI * 2.0) / segs;
        for (int i = 0; i < segs; i++) {
            double a0 = i * step;
            double a1 = (i + 1) * step;
            float x0 = cx + (float) (Math.cos(a0) * radius);
            float y0 = cy + (float) (Math.sin(a0) * radius);
            float x1 = cx + (float) (Math.cos(a1) * radius);
            float y1 = cy + (float) (Math.sin(a1) * radius);
            // RenderType.gui() 使用 QUADS，提交 (center, center, p1, p0) 保持逆时针绕序
            vc.vertex(pose, cx, cy, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, cx, cy, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, x1, y1, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, x0, y0, 0).color(r, g, b, a).endVertex();
        }
    }

    /**
     * 单批四边形绘制圆环/圆弧描边（支持全圆或进度弧）。
     */
    public static void arcRing(GuiGraphics graphics, float cx, float cy, float innerRadius, float outerRadius,
                               double startRadians, double endRadians, int segments, int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a == 0 || outerRadius <= innerRadius || outerRadius <= 0.0f) {
            return;
        }
        double sweep = endRadians - startRadians;
        if (Math.abs(sweep) < 1e-5) {
            return;
        }
        int segs = UiMath.clamp(segments, 8, 128);
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        Matrix4f pose = graphics.pose().last().pose();
        VertexConsumer vc = graphics.bufferSource().getBuffer(RenderType.gui());
        double step = sweep / segs;
        for (int i = 0; i < segs; i++) {
            double a0 = startRadians + i * step;
            double a1 = startRadians + (i + 1) * step;
            float cos0 = (float) Math.cos(a0);
            float sin0 = (float) Math.sin(a0);
            float cos1 = (float) Math.cos(a1);
            float sin1 = (float) Math.sin(a1);

            vc.vertex(pose, cx + cos0 * innerRadius, cy + sin0 * innerRadius, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, cx + cos0 * outerRadius, cy + sin0 * outerRadius, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, cx + cos1 * outerRadius, cy + sin1 * outerRadius, 0).color(r, g, b, a).endVertex();
            vc.vertex(pose, cx + cos1 * innerRadius, cy + sin1 * innerRadius, 0).color(r, g, b, a).endVertex();
        }
    }

    /** 单行裁剪文本绘制。 */
    public static void drawClippedText(GuiGraphics graphics, Font font, String text,
                                       int x, int y, int maxWidth, int argb, boolean shadow) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return;
        }
        String fitted = UiMath.truncateWithEllipsis(text, maxWidth, font::width);
        graphics.drawString(font, fitted, x, y, argb, shadow);
    }

    /** 居中单行裁剪文本绘制。 */
    public static void drawCenteredText(GuiGraphics graphics, Font font, String text,
                                        int centerX, int y, int maxWidth, int argb, boolean shadow) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return;
        }
        String fitted = UiMath.truncateWithEllipsis(text, maxWidth, font::width);
        int w = font.width(fitted);
        graphics.drawString(font, fitted, centerX - w / 2, y, argb, shadow);
    }
}
