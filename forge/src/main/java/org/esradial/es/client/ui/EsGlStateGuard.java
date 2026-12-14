package org.esradial.es.client.ui;

import com.mojang.blaze3d.systems.RenderSystem;
import org.lwjgl.opengl.GL11;

/**
 * 轻量级 {@link AutoCloseable} OpenGL 渲染状态守卫。
 *
 * <p>用于取代各处重复手写的 3 套冗长 GL 状态快照器，避免每帧 30+ 次同步 {@code glGet*} 造成管线阻塞，
 * 仅保存并恢复 2D HUD / 叠层最常改动的混合、深度测试与着色器颜色状态。</p>
 */
public final class EsGlStateGuard implements AutoCloseable {
    private final boolean blendEnabled;
    private final boolean depthTestEnabled;
    private final boolean cullEnabled;
    private final float[] prevColor;

    private EsGlStateGuard() {
        this.blendEnabled = GL11.glIsEnabled(GL11.GL_BLEND);
        this.depthTestEnabled = GL11.glIsEnabled(GL11.GL_DEPTH_TEST);
        this.cullEnabled = GL11.glIsEnabled(GL11.GL_CULL_FACE);
        float[] c = RenderSystem.getShaderColor();
        this.prevColor = new float[]{c[0], c[1], c[2], c[3]};
    }

    /** 捕获当前轻量 GL 状态并启用标准 2D Alpha 混合。 */
    public static EsGlStateGuard begin2DBlend() {
        EsGlStateGuard guard = new EsGlStateGuard();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        return guard;
    }

    @Override
    public void close() {
        RenderSystem.setShaderColor(prevColor[0], prevColor[1], prevColor[2], prevColor[3]);
        if (blendEnabled) {
            RenderSystem.enableBlend();
        } else {
            RenderSystem.disableBlend();
        }
        if (depthTestEnabled) {
            RenderSystem.enableDepthTest();
        } else {
            RenderSystem.disableDepthTest();
        }
        if (cullEnabled) {
            RenderSystem.enableCull();
        } else {
            RenderSystem.disableCull();
        }
    }
}
