package org.esradial.es.util;

import java.util.function.ToIntFunction;

/**
 * ES 系列跨模组统一的 UI 数学、缓动、等比缩放、色值混色与文本处理工具。
 */
public final class UiMath {
    private UiMath() { }

    /** 整型区间裁剪。 */
    public static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 浮点区间裁剪。 */
    public static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 双精度区间裁剪。 */
    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    /** 线性插值。 */
    public static double lerp(double a, double b, double t) {
        return a + (b - a) * clamp(t, 0.0, 1.0);
    }

    /** 三次缓出曲线（统一取代各模组重复实现的 easeOutCubic）。 */
    public static double easeOutCubic(double t) {
        double c = clamp(t, 0.0, 1.0);
        double inv = 1.0 - c;
        return 1.0 - inv * inv * inv;
    }

    /** 三次缓入缓出曲线。 */
    public static double easeInOutCubic(double t) {
        double c = clamp(t, 0.0, 1.0);
        return c < 0.5 ? 4.0 * c * c * c : 1.0 - Math.pow(-2.0 * c + 2.0, 3) * 0.5;
    }

    /** ARGB 颜色线性插值。 */
    public static int lerpArgb(int fromArgb, int toArgb, double t) {
        double c = clamp(t, 0.0, 1.0);
        int a = (int) Math.round(((fromArgb >>> 24) & 0xFF) * (1.0 - c) + ((toArgb >>> 24) & 0xFF) * c);
        int r = (int) Math.round(((fromArgb >>> 16) & 0xFF) * (1.0 - c) + ((toArgb >>> 16) & 0xFF) * c);
        int g = (int) Math.round(((fromArgb >>> 8) & 0xFF) * (1.0 - c) + ((toArgb >>> 8) & 0xFF) * c);
        int b = (int) Math.round((fromArgb & 0xFF) * (1.0 - c) + (toArgb & 0xFF) * c);
        return (clamp(a, 0, 255) << 24)
                | (clamp(r, 0, 255) << 16)
                | (clamp(g, 0, 255) << 8)
                | clamp(b, 0, 255);
    }

    /** 按比例缩放 ARGB 通道的透明度（保留原 RGB）。 */
    public static int multiplyAlpha(int argb, double factor) {
        int a = clamp((int) Math.round(((argb >>> 24) & 0xFF) * clamp(factor, 0.0, 1.0)), 0, 255);
        return (a << 24) | (argb & 0x00FFFFFF);
    }

    /** 替换 ARGB 的透明度通道（0..255）。 */
    public static int withAlpha(int argb, int alpha) {
        return (clamp(alpha, 0, 255) << 24) | (argb & 0x00FFFFFF);
    }

    /** 等比适配矩形结果。 */
    public record FitRect(int x, int y, int width, int height) { }

    /**
     * 将源尺寸 {@code (srcW, srcH)} 按纵横比居中适配至目标容器 {@code (boxX, boxY, boxW, boxH)} 内。
     */
    public static FitRect aspectFit(int srcW, int srcH, int boxX, int boxY, int boxW, int boxH) {
        if (srcW <= 0 || srcH <= 0 || boxW <= 0 || boxH <= 0) {
            return new FitRect(boxX, boxY, Math.max(0, boxW), Math.max(0, boxH));
        }
        double scale = Math.min(boxW / (double) srcW, boxH / (double) srcH);
        int w = Math.max(1, (int) Math.round(srcW * scale));
        int h = Math.max(1, (int) Math.round(srcH * scale));
        int x = boxX + (boxW - w) / 2;
        int y = boxY + (boxH - h) / 2;
        return new FitRect(x, y, w, h);
    }

    /**
     * 高效剥离 Minecraft {@code §x} 颜色与样式代码，避免高频正则编译。
     */
    public static String stripFormatting(String input) {
        if (input == null || input.isEmpty() || input.indexOf('\u00A7') < 0) {
            return input == null ? "" : input;
        }
        StringBuilder out = new StringBuilder(input.length());
        for (int i = 0; i < input.length(); i++) {
            char ch = input.charAt(i);
            if (ch == '\u00A7' && i + 1 < input.length()) {
                i++;
                continue;
            }
            out.append(ch);
        }
        return out.toString();
    }

    /**
     * 使用二分查找将文本裁剪至不超过 {@code maxWidth} 像素，超长时附加省略号 {@code "…"}。
     *
     * <p>相比逐字符截断，复杂度从 O(N) 降至 O(log N)，大幅减少渲染帧内文本测量开销。</p>
     */
    public static String truncateWithEllipsis(String text, int maxWidth, ToIntFunction<String> widthMeasurer) {
        if (text == null || text.isEmpty() || maxWidth <= 0) {
            return "";
        }
        if (widthMeasurer.applyAsInt(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "…";
        int ellipsisWidth = widthMeasurer.applyAsInt(ellipsis);
        if (ellipsisWidth > maxWidth) {
            return "";
        }
        int budget = maxWidth - ellipsisWidth;
        int lo = 0;
        int hi = text.length();
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            // 避免截断代理对中间
            if (mid < text.length() && Character.isLowSurrogate(text.charAt(mid))) {
                mid--;
            }
            if (mid <= lo) {
                break;
            }
            if (widthMeasurer.applyAsInt(text.substring(0, mid)) <= budget) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return text.substring(0, lo) + ellipsis;
    }
}
