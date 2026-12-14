package org.esradial.es.client.ui;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * ES 系列跨模组统一 UI 主题与色板定义。
 *
 * <p>Espetro、EsPoints、EsVoice 统一读取此主题，确保皮肤切换一处生效，
 * 避免各模组拷贝多份彼此漂移的硬编码颜色常量。</p>
 */
public final class EsTheme {
    private static volatile boolean darkMode = true;
    private static final AtomicInteger REVISION = new AtomicInteger(1);

    private EsTheme() { }

    public static boolean isDarkMode() {
        return darkMode;
    }

    public static void setDarkMode(boolean dark) {
        if (darkMode != dark) {
            darkMode = dark;
            REVISION.incrementAndGet();
        }
    }

    /** 主题修订号；轮盘与缓存组件可 O(1) 比对决定是否重建样式。 */
    public static int revision() {
        return REVISION.get();
    }

    public static int surfaceBg() {
        return darkMode ? 0xD8151A20 : 0xE6F2F4F7;
    }

    public static int panelBg() {
        return darkMode ? 0xCC1E252E : 0xD9FFFFFF;
    }

    public static int panelHoverBg() {
        return darkMode ? 0xE0293340 : 0xECE7EDF5;
    }

    public static int panelActiveBg() {
        return darkMode ? 0xEB334254 : 0xF0DCE7F5;
    }

    public static int borderSubtle() {
        return darkMode ? 0x55DCE6F0 : 0x44243040;
    }

    public static int borderFocus() {
        return darkMode ? 0xCC7FB6F5 : 0xCC2C6ED5;
    }

    public static int textPrimary() {
        return darkMode ? 0xFFF2F5F8 : 0xFF18202A;
    }

    public static int textSecondary() {
        return darkMode ? 0xFFA7B4C4 : 0xFF526072;
    }

    public static int textMuted() {
        return darkMode ? 0xFF728091 : 0xFF8391A1;
    }

    public static int accentPrimary() {
        return 0xFF4A90E2;
    }

    public static int accentSuccess() {
        return 0xFF4CAF7D;
    }

    public static int accentWarning() {
        return 0xFFE6A23C;
    }

    public static int accentDanger() {
        return 0xFFD9534F;
    }
}
