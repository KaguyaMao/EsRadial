package org.esradial.es.client.ui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.esradial.es.util.UiMath;

/**
 * ES 系列原生通用屏幕基类，内置 {@link EsWidget} 根容器与平滑淡入动效。
 *
 * <p>零外部 UI 框架依赖，供 EsVoice、EsPoints 及 Espetro 新界面直接继承复用。</p>
 */
public abstract class EsScreen extends Screen {
    protected EsWidget root;
    private long openedAtNanos;

    protected EsScreen(Component title) {
        super(title);
    }

    @Override
    protected void init() {
        super.init();
        if (openedAtNanos == 0L) {
            openedAtNanos = System.nanoTime();
        }
        root = new EsWidget(0, 0, width, height);
        buildContent(root);
    }

    /** 子类重写此方法向 {@code root} 填充界面组件。 */
    protected abstract void buildContent(EsWidget root);

    /** 重新构建控件树（例如切换分页或筛选条件时调用）。 */
    protected final void rebuildContent() {
        if (root == null) {
            root = new EsWidget(0, 0, width, height);
        } else {
            root.setSize(width, height);
            root.clearChildren();
        }
        buildContent(root);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        double alpha = UiMath.easeOutCubic((System.nanoTime() - openedAtNanos) / 160_000_000.0);
        graphics.fill(0, 0, width, height, UiMath.multiplyAlpha(EsTheme.surfaceBg(), alpha * 0.72));
        renderBackdrop(graphics, mouseX, mouseY, partialTick);
        if (root != null) {
            root.render(graphics, 0, 0, mouseX, mouseY, partialTick);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    /** 子类可选覆写的背景层钩子。 */
    protected void renderBackdrop(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) { }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (root != null && root.mouseClicked(mouseX, mouseY, button, 0, 0)) {
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (root != null && root.mouseDragged(mouseX, mouseY, button, dragX, dragY, 0, 0)) {
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (root != null && root.mouseReleased(mouseX, mouseY, button, 0, 0)) {
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (root != null && root.mouseScrolled(mouseX, mouseY, delta, 0, 0)) {
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (root != null && root.keyPressed(keyCode, scanCode, modifiers)) {
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (root != null && root.charTyped(codePoint, modifiers)) {
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
