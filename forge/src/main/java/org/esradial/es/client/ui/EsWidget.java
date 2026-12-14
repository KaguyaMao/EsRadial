package org.esradial.es.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import org.esradial.es.util.UiMath;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.Supplier;

/**
 * ES 系列轻量原生 UI 控件树基类与常用标准控件。
 *
 * <p>零外部 UI 模组依赖（取代 MUtil、HcrAuiWidgets 与 EsvoiceMutilWidgets），
 * 所有模组共用统一的坐标树、命中检测、裁剪与主题渲染。</p>
 */
public class EsWidget {
    protected int x;
    protected int y;
    protected int width;
    protected int height;
    protected boolean visible = true;
    protected boolean enabled = true;
    protected boolean hovered;
    protected final List<EsWidget> children = new ArrayList<>();

    public EsWidget(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
    }

    public <T extends EsWidget> T addChild(T child) {
        if (child != null) {
            children.add(child);
        }
        return child;
    }

    public void clearChildren() {
        children.clear();
    }

    public List<EsWidget> children() {
        return Collections.unmodifiableList(children);
    }

    public int x() { return x; }
    public int y() { return y; }
    public int width() { return width; }
    public int height() { return height; }
    public boolean isVisible() { return visible; }
    public boolean isEnabled() { return enabled; }

    public void setPosition(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setSize(int width, int height) {
        this.width = Math.max(0, width);
        this.height = Math.max(0, height);
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean contains(double absX, double absY, int originX, int originY) {
        int rx = originX + x;
        int ry = originY + y;
        return visible && absX >= rx && absX < rx + width && absY >= ry && absY < ry + height;
    }

    public void render(GuiGraphics graphics, int originX, int originY, int mouseX, int mouseY, float partialTick) {
        if (!visible) {
            return;
        }
        int absX = originX + x;
        int absY = originY + y;
        this.hovered = enabled && mouseX >= absX && mouseX < absX + width && mouseY >= absY && mouseY < absY + height;
        renderSelf(graphics, absX, absY, mouseX, mouseY, partialTick);
        for (EsWidget child : children) {
            child.render(graphics, absX, absY, mouseX, mouseY, partialTick);
        }
    }

    protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
        // 默认容器不绘制内容
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button, int originX, int originY) {
        if (!visible || !enabled) {
            return false;
        }
        int absX = originX + x;
        int absY = originY + y;
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseClicked(mouseX, mouseY, button, absX, absY)) {
                return true;
            }
        }
        return onClick(mouseX, mouseY, button, absX, absY);
    }

    protected boolean onClick(double mouseX, double mouseY, int button, int absX, int absY) {
        return false;
    }

    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY,
                                int originX, int originY) {
        if (!visible || !enabled) {
            return false;
        }
        int absX = originX + x;
        int absY = originY + y;
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseDragged(mouseX, mouseY, button, dragX, dragY, absX, absY)) {
                return true;
            }
        }
        return onDrag(mouseX, mouseY, button, dragX, dragY, absX, absY);
    }

    protected boolean onDrag(double mouseX, double mouseY, int button, double dragX, double dragY,
                             int absX, int absY) {
        return false;
    }

    public boolean mouseReleased(double mouseX, double mouseY, int button, int originX, int originY) {
        if (!visible) {
            return false;
        }
        int absX = originX + x;
        int absY = originY + y;
        boolean handled = false;
        for (int i = children.size() - 1; i >= 0; i--) {
            handled |= children.get(i).mouseReleased(mouseX, mouseY, button, absX, absY);
        }
        return onRelease(mouseX, mouseY, button, absX, absY) || handled;
    }

    protected boolean onRelease(double mouseX, double mouseY, int button, int absX, int absY) {
        return false;
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double delta, int originX, int originY) {
        if (!visible || !enabled) {
            return false;
        }
        int absX = originX + x;
        int absY = originY + y;
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).mouseScrolled(mouseX, mouseY, delta, absX, absY)) {
                return true;
            }
        }
        return onScroll(mouseX, mouseY, delta, absX, absY);
    }

    protected boolean onScroll(double mouseX, double mouseY, double delta, int absX, int absY) {
        return false;
    }

    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!visible || !enabled) {
            return false;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).keyPressed(keyCode, scanCode, modifiers)) {
                return true;
            }
        }
        return false;
    }

    public boolean charTyped(char codePoint, int modifiers) {
        if (!visible || !enabled) {
            return false;
        }
        for (int i = children.size() - 1; i >= 0; i--) {
            if (children.get(i).charTyped(codePoint, modifiers)) {
                return true;
            }
        }
        return false;
    }

    /** 面板背景容器。 */
    public static final class Panel extends EsWidget {
        private final Supplier<Integer> bgSupplier;
        private final Supplier<Integer> borderSupplier;

        public Panel(int x, int y, int width, int height) {
            this(x, y, width, height, EsTheme::panelBg, EsTheme::borderSubtle);
        }

        public Panel(int x, int y, int width, int height,
                     Supplier<Integer> bgSupplier, Supplier<Integer> borderSupplier) {
            super(x, y, width, height);
            this.bgSupplier = bgSupplier;
            this.borderSupplier = borderSupplier;
        }

        @Override
        protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
            EsPaint.panel(graphics, absX, absY, width, height, bgSupplier.get(), borderSupplier.get());
        }
    }

    /** 动态单行文本标签。 */
    public static final class Label extends EsWidget {
        private final Supplier<String> textSupplier;
        private final Supplier<Integer> colorSupplier;
        private final boolean centered;

        public Label(int x, int y, int width, int height, Supplier<String> textSupplier,
                     Supplier<Integer> colorSupplier, boolean centered) {
            super(x, y, width, height);
            this.textSupplier = textSupplier;
            this.colorSupplier = colorSupplier;
            this.centered = centered;
        }

        @Override
        protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
            Font font = Minecraft.getInstance().font;
            String text = textSupplier.get();
            int textY = absY + Math.max(0, (height - font.lineHeight) / 2);
            if (centered) {
                EsPaint.drawCenteredText(graphics, font, text, absX + width / 2, textY, width, colorSupplier.get(), false);
            } else {
                EsPaint.drawClippedText(graphics, font, text, absX, textY, width, colorSupplier.get(), false);
            }
        }
    }

    /** 标准动作按钮（支持高亮激活态与禁用态）。 */
    public static final class Button extends EsWidget {
        private final Supplier<String> labelSupplier;
        private final Runnable onPress;
        private final BooleanSupplier activeSupplier;

        public Button(int x, int y, int width, int height, String label, Runnable onPress) {
            this(x, y, width, height, () -> label, onPress, () -> false);
        }

        public Button(int x, int y, int width, int height, Supplier<String> labelSupplier,
                      Runnable onPress, BooleanSupplier activeSupplier) {
            super(x, y, width, height);
            this.labelSupplier = labelSupplier;
            this.onPress = onPress;
            this.activeSupplier = activeSupplier;
        }

        @Override
        protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
            boolean active = activeSupplier.getAsBoolean();
            int bg = !enabled ? UiMath.multiplyAlpha(EsTheme.panelBg(), 0.5)
                    : active ? EsTheme.panelActiveBg()
                    : hovered ? EsTheme.panelHoverBg() : EsTheme.panelBg();
            int border = active ? EsTheme.accentPrimary() : (hovered ? EsTheme.borderFocus() : EsTheme.borderSubtle());
            EsPaint.panel(graphics, absX, absY, width, height, bg, border);
            Font font = Minecraft.getInstance().font;
            int color = enabled ? EsTheme.textPrimary() : EsTheme.textMuted();
            EsPaint.drawCenteredText(graphics, font, labelSupplier.get(),
                    absX + width / 2, absY + (height - font.lineHeight) / 2, width - 8, color, false);
        }

        @Override
        protected boolean onClick(double mouseX, double mouseY, int button, int absX, int absY) {
            if (button == 0 && hovered && enabled) {
                onPress.run();
                return true;
            }
            return false;
        }
    }

    /** 开关切换按钮。 */
    public static final class Toggle extends EsWidget {
        private final String label;
        private final BooleanSupplier stateGetter;
        private final Consumer<Boolean> stateSetter;

        public Toggle(int x, int y, int width, int height, String label,
                      BooleanSupplier stateGetter, Consumer<Boolean> stateSetter) {
            super(x, y, width, height);
            this.label = label;
            this.stateGetter = stateGetter;
            this.stateSetter = stateSetter;
        }

        @Override
        protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
            boolean on = stateGetter.getAsBoolean();
            int bg = hovered ? EsTheme.panelHoverBg() : EsTheme.panelBg();
            int border = on ? EsTheme.accentSuccess() : EsTheme.borderSubtle();
            EsPaint.panel(graphics, absX, absY, width, height, bg, border);

            Font font = Minecraft.getInstance().font;
            int ty = absY + (height - font.lineHeight) / 2;
            EsPaint.drawClippedText(graphics, font, label, absX + 8, ty, width - 48, EsTheme.textPrimary(), false);
            String badge = on ? "开" : "关";
            int badgeColor = on ? EsTheme.accentSuccess() : EsTheme.textMuted();
            EsPaint.drawCenteredText(graphics, font, badge, absX + width - 20, ty, 32, badgeColor, false);
        }

        @Override
        protected boolean onClick(double mouseX, double mouseY, int button, int absX, int absY) {
            if (button == 0 && hovered && enabled) {
                stateSetter.accept(!stateGetter.getAsBoolean());
                return true;
            }
            return false;
        }
    }

    /** 连续数值滑块（范围 {@code 0.0 .. 1.0}）。 */
    public static final class Slider extends EsWidget {
        private final Supplier<String> captionSupplier;
        private final Supplier<Double> valueGetter;
        private final DoubleConsumer valueSetter;
        private boolean dragging;

        public Slider(int x, int y, int width, int height,
                      Supplier<String> captionSupplier,
                      Supplier<Double> valueGetter,
                      DoubleConsumer valueSetter) {
            super(x, y, width, height);
            this.captionSupplier = captionSupplier;
            this.valueGetter = valueGetter;
            this.valueSetter = valueSetter;
        }

        @Override
        protected void renderSelf(GuiGraphics graphics, int absX, int absY, int mouseX, int mouseY, float partialTick) {
            double v = UiMath.clamp(valueGetter.get(), 0.0, 1.0);
            EsPaint.panel(graphics, absX, absY, width, height, EsTheme.panelBg(),
                    dragging || hovered ? EsTheme.borderFocus() : EsTheme.borderSubtle());
            int fillW = (int) Math.round((width - 2) * v);
            if (fillW > 0) {
                graphics.fill(absX + 1, absY + 1, absX + 1 + fillW, absY + height - 1,
                        UiMath.withAlpha(EsTheme.accentPrimary(), 120));
            }
            int knobX = absX + 1 + UiMath.clamp(fillW - 2, 0, Math.max(0, width - 6));
            graphics.fill(knobX, absY + 1, knobX + 4, absY + height - 1, EsTheme.accentPrimary());

            Font font = Minecraft.getInstance().font;
            EsPaint.drawCenteredText(graphics, font, captionSupplier.get(),
                    absX + width / 2, absY + (height - font.lineHeight) / 2, width - 10, EsTheme.textPrimary(), false);
        }

        @Override
        protected boolean onClick(double mouseX, double mouseY, int button, int absX, int absY) {
            if (button == 0 && hovered && enabled) {
                dragging = true;
                updateFromMouse(mouseX, absX);
                return true;
            }
            return false;
        }

        @Override
        protected boolean onDrag(double mouseX, double mouseY, int button, double dragX, double dragY,
                                 int absX, int absY) {
            if (dragging) {
                updateFromMouse(mouseX, absX);
                return true;
            }
            return false;
        }

        @Override
        protected boolean onRelease(double mouseX, double mouseY, int button, int absX, int absY) {
            if (dragging) {
                dragging = false;
                return true;
            }
            return false;
        }

        private void updateFromMouse(double mouseX, int absX) {
            if (width <= 2) {
                return;
            }
            double ratio = UiMath.clamp((mouseX - (absX + 1)) / (width - 2.0), 0.0, 1.0);
            valueSetter.accept(ratio);
        }
    }
}
