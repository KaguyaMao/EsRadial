package org.esradial.es.api;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 战术地图客户端渲染与交互 SPI，由 EsPoints 在客户端注册实现，供 Espetro 部署界面与战术 HUD 直接调用。
 *
 * <p>彻底取代原 {@code HcrTacticalMapBridge} 与 {@code TacticalHud} 中的断裂反射调用。</p>
 */
public interface TacticalMapService {
    /** 渲染嵌入式战术地图区域（用于 J 键统一部署界面）。 */
    void renderEmbeddedMap(GuiGraphics graphics, int x, int y, int width, int height,
                           int mouseX, int mouseY, float partialTick);

    /** 处理嵌入式地图鼠标点击。 */
    boolean mouseClicked(double mouseX, double mouseY, int button);

    /** 处理嵌入式地图鼠标拖拽。 */
    boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY);

    /** 处理嵌入式地图鼠标松开。 */
    boolean mouseReleased(double mouseX, double mouseY, int button);

    /** 处理嵌入式地图鼠标滚轮缩放。 */
    boolean mouseScrolled(double mouseX, double mouseY, double delta);

    /** 将世界坐标格式化为三级战术网格地址（如 {@code (F,1,1,1)}）。 */
    String formatGridAddress(double worldX, double worldZ);

    /** 查询指定载具类型的战术地图图标纹理（优先采用编制指定的 mapIcon）。 */
    @Nullable
    ResourceLocation resolveVehicleIcon(String vehicleType, @Nullable String mapIcon);

    /** 查取指定队友在地图上的简要状态文案（如网格号或阵亡/载具态）。 */
    @Nullable
    String rosterStatus(UUID playerId);

    /** 查取指定队友在部署面板侧栏的整型状态码（0=默认/存活，1=倒地，2=载具内等）。 */
    default int rosterStatusCode(UUID playerId) {
        return 0;
    }

    /** 增大战术地图渲染范围（缩小视野缩放比）。 */
    default void increaseRenderRange() {
    }

    /** 减小战术地图渲染范围（放大视野缩放比）。 */
    default void decreaseRenderRange() {
    }

    /** 高亮当前选中的部署点坐标。 */
    default void setSelectedDeploymentPoint(double worldX, double worldZ) {
    }

    /** 清除当前选中的部署点高亮。 */
    default void clearSelectedDeploymentPoint() {
    }

    /** 隐藏 V 键小地图（打开全屏部署界面时调用）。 */
    default void hideMinimap() {
    }

    /** 更新嵌入式地图的显示选项（如图层开关、图标缩放等）。 */
    default void setDisplayOption(int optionIndex, double value) {
    }

    /** 绘制阵营旗帜纹理（未注册或无纹理时静默跳过）。 */
    default void drawFactionFlag(GuiGraphics graphics, String path, int x, int y, int width, int height) {
    }

    /** 在罗盘条上叠加绘制战术标点方位图标。 */
    default void renderCompassMarkers(GuiGraphics graphics, float headingDegrees,
                                      int centerX, int halfWidth, int y) {
    }
}
