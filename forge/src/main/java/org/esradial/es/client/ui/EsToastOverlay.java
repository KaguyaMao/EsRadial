package org.esradial.es.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.EventPriority;
import org.esradial.es.client.EsClientSessionRegistry;
import org.esradial.es.util.UiMath;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;

/**
 * 轻量级原生 Toast 滑入通知叠层。
 *
 * <p>同时覆盖游戏内 HUD 与打开 Screen 的顶层，彻底取代 Espetro 与 EsVoice 对 AuraTip
 * 及自编译 fork 的强制依赖。</p>
 */
public final class EsToastOverlay {
    private static final int MAX_VISIBLE = 4;
    private static final int CARD_WIDTH = 220;
    private static final int CARD_PADDING = 8;
    private static final int CARD_GAP = 6;
    private static final long SLIDE_MILLIS = 180L;

    public enum Level {
        INFO, SUCCESS, WARNING, ERROR
    }

    private record ToastItem(String title, String message, Level level, long createdAtMs, long durationMs) { }

    private static final Deque<ToastItem> QUEUE = new ArrayDeque<>();
    private static volatile boolean initialized;

    private EsToastOverlay() { }

    public static synchronized void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, EsToastOverlay::onRenderGui);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, EsToastOverlay::onRenderScreen);
        EsClientSessionRegistry.registerCleanup(EsToastOverlay::clear);
    }

    /** 入队一条滑入通知卡片（线程安全，可从网络回调调用）。 */
    public static void push(String title, String message, Level level, long durationMillis) {
        long safeDuration = Math.max(1200L, Math.min(15_000L, durationMillis));
        synchronized (QUEUE) {
            QUEUE.addFirst(new ToastItem(
                    UiMath.stripFormatting(title),
                    UiMath.stripFormatting(message),
                    level == null ? Level.INFO : level,
                    System.currentTimeMillis(),
                    safeDuration
            ));
            while (QUEUE.size() > MAX_VISIBLE * 2) {
                QUEUE.removeLast();
            }
        }
    }

    public static void clear() {
        synchronized (QUEUE) {
            QUEUE.clear();
        }
    }

    private static void onRenderGui(RenderGuiEvent.Post event) {
        if (Minecraft.getInstance().screen == null) {
            render(event.getGuiGraphics(), event.getWindow().getGuiScaledWidth(), event.getWindow().getGuiScaledHeight());
        }
    }

    private static void onRenderScreen(ScreenEvent.Render.Post event) {
        Minecraft mc = Minecraft.getInstance();
        render(event.getGuiGraphics(), mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight());
    }

    private static void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        long now = System.currentTimeMillis();
        ToastItem[] snapshot;
        synchronized (QUEUE) {
            Iterator<ToastItem> it = QUEUE.iterator();
            while (it.hasNext()) {
                ToastItem item = it.next();
                if (now - item.createdAtMs >= item.durationMs) {
                    it.remove();
                }
            }
            if (QUEUE.isEmpty()) {
                return;
            }
            snapshot = QUEUE.toArray(ToastItem[]::new);
        }

        Font font = Minecraft.getInstance().font;
        int y = Math.max(24, screenHeight / 2 - 90);
        int drawn = 0;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, 800.0F);
        try {
            for (ToastItem item : snapshot) {
                if (drawn >= MAX_VISIBLE) {
                    break;
                }
                long elapsed = now - item.createdAtMs;
                long remaining = item.durationMs - elapsed;
                double slide = 1.0;
                if (elapsed < SLIDE_MILLIS) {
                    slide = UiMath.easeOutCubic(elapsed / (double) SLIDE_MILLIS);
                } else if (remaining < SLIDE_MILLIS) {
                    slide = UiMath.easeOutCubic(remaining / (double) SLIDE_MILLIS);
                }

                int cardHeight = item.message.isEmpty() ? 26 : 38;
                int targetX = screenWidth - CARD_WIDTH - 12;
                int x = (int) Math.round(UiMath.lerp(screenWidth + 16, targetX, slide));
                int accent = accentFor(item.level);

                graphics.fill(x, y, x + CARD_WIDTH, y + cardHeight, UiMath.multiplyAlpha(EsTheme.panelBg(), slide));
                graphics.fill(x, y, x + 3, y + cardHeight, UiMath.multiplyAlpha(accent, slide));
                graphics.renderOutline(x, y, CARD_WIDTH, cardHeight, UiMath.multiplyAlpha(EsTheme.borderSubtle(), slide));

                String titleText = UiMath.truncateWithEllipsis(item.title, CARD_WIDTH - CARD_PADDING * 2 - 4, font::width);
                graphics.drawString(font, titleText, x + CARD_PADDING + 2, y + 6,
                        UiMath.multiplyAlpha(EsTheme.textPrimary(), slide), false);

                if (!item.message.isEmpty()) {
                    String msgText = UiMath.truncateWithEllipsis(item.message, CARD_WIDTH - CARD_PADDING * 2 - 4, font::width);
                    graphics.drawString(font, msgText, x + CARD_PADDING + 2, y + 19,
                            UiMath.multiplyAlpha(EsTheme.textSecondary(), slide), false);
                }

                // 底部剩余时长进度细条
                double ratio = UiMath.clamp(remaining / (double) item.durationMs, 0.0, 1.0);
                int barW = (int) Math.round((CARD_WIDTH - 3) * ratio);
                if (barW > 0) {
                    graphics.fill(x + 3, y + cardHeight - 2, x + 3 + barW, y + cardHeight,
                            UiMath.multiplyAlpha(accent, slide * 0.85));
                }

                y += cardHeight + CARD_GAP;
                drawn++;
            }
        } finally {
            graphics.pose().popPose();
        }
    }

    private static int accentFor(Level level) {
        return switch (level) {
            case SUCCESS -> EsTheme.accentSuccess();
            case WARNING -> EsTheme.accentWarning();
            case ERROR -> EsTheme.accentDanger();
            case INFO -> EsTheme.accentPrimary();
        };
    }
}
