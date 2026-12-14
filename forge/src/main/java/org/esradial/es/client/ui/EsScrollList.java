package org.esradial.es.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import org.esradial.es.util.UiMath;

/**
 * 带裁剪区与惯性阻尼的通用垂直滚动容器，统一取代各模组重复拷贝的 {@code ScrollableList}。
 */
public final class EsScrollList extends EsWidget {
    private double scrollOffset;
    private double scrollVelocity;
    private int contentHeight;
    private long lastRenderMillis;

    public EsScrollList(int x, int y, int width, int height) {
        super(x, y, width, height);
    }

    public void setContentHeight(int contentHeight) {
        this.contentHeight = Math.max(0, contentHeight);
        clampScroll();
    }

    public int contentHeight() {
        return contentHeight;
    }

    public double scrollOffset() {
        return scrollOffset;
    }

    public void setScrollOffset(double offset) {
        this.scrollOffset = offset;
        clampScroll();
    }

    @Override
    public void render(GuiGraphics graphics, int originX, int originY, int mouseX, int mouseY, float partialTick) {
        if (!visible) {
            return;
        }
        int absX = originX + x;
        int absY = originY + y;
        this.hovered = enabled && mouseX >= absX && mouseX < absX + width && mouseY >= absY && mouseY < absY + height;
        stepInertia();

        graphics.enableScissor(absX, absY, absX + width, absY + height);
        try {
            int offsetY = absY - (int) Math.round(scrollOffset);
            for (EsWidget child : children) {
                if (!child.isVisible()) {
                    continue;
                }
                int cy = offsetY + child.y();
                if (cy + child.height() < absY || cy > absY + height) {
                    continue;
                }
                child.render(graphics, absX, offsetY, mouseX, mouseY, partialTick);
            }
        } finally {
            graphics.disableScissor();
        }

        drawScrollbar(graphics, absX, absY);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button, int originX, int originY) {
        if (!contains(mouseX, mouseY, originX, originY)) {
            return false;
        }
        int absX = originX + x;
        int offsetY = originY + y - (int) Math.round(scrollOffset);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseClicked(mouseX, mouseY, button, absX, offsetY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY,
                                int originX, int originY) {
        int absX = originX + x;
        int offsetY = originY + y - (int) Math.round(scrollOffset);
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseDragged(mouseX, mouseY, button, dragX, dragY, absX, offsetY)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button, int originX, int originY) {
        int absX = originX + x;
        int offsetY = originY + y - (int) Math.round(scrollOffset);
        boolean handled = false;
        for (int i = children.size() - 1; i >= 0; i--) {
            handled |= children.get(i).mouseReleased(mouseX, mouseY, button, absX, offsetY);
        }
        return handled;
    }

    @Override
    protected boolean onScroll(double mouseX, double mouseY, double delta, int absX, int absY) {
        if (hovered && maxScroll() > 0) {
            scrollVelocity -= delta * 24.0;
            return true;
        }
        return false;
    }

    private double maxScroll() {
        return Math.max(0.0, contentHeight - height);
    }

    private void clampScroll() {
        double max = maxScroll();
        if (scrollOffset < 0.0) {
            scrollOffset = 0.0;
            scrollVelocity = 0.0;
        } else if (scrollOffset > max) {
            scrollOffset = max;
            scrollVelocity = 0.0;
        }
    }

    private void stepInertia() {
        long now = System.currentTimeMillis();
        if (lastRenderMillis == 0L) {
            lastRenderMillis = now;
            return;
        }
        double dt = UiMath.clamp((now - lastRenderMillis) / 1000.0, 0.0, 0.05);
        lastRenderMillis = now;
        if (Math.abs(scrollVelocity) < 0.1) {
            scrollVelocity = 0.0;
            return;
        }
        scrollOffset += scrollVelocity * dt * 12.0;
        scrollVelocity *= Math.pow(0.08, dt);
        clampScroll();
    }

    private void drawScrollbar(GuiGraphics graphics, int absX, int absY) {
        double max = maxScroll();
        if (max <= 0 || contentHeight <= 0) {
            return;
        }
        int barX = absX + width - 4;
        graphics.fill(barX, absY + 2, barX + 2, absY + height - 2, UiMath.withAlpha(EsTheme.borderSubtle(), 70));
        int trackH = Math.max(1, height - 4);
        int thumbH = UiMath.clamp((int) Math.round(trackH * (height / (double) contentHeight)), 18, trackH);
        int thumbY = absY + 2 + (int) Math.round((trackH - thumbH) * (scrollOffset / max));
        graphics.fill(barX, thumbY, barX + 2, thumbY + thumbH, EsTheme.accentPrimary());
    }
}
