package org.esradial;

import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

/**
 * ES 系列统一共享底座与轮盘库入口。
 *
 * <p>服务端仅承载跨模组 SPI、事件总线与安全网络基础设施，零客户端 UI 依赖；
 * 客户端自动初始化轮盘引擎、会话清理中心、动态纹理缓存与原生 Toast 通知。</p>
 */
@Mod("esradial")
public final class EsRadial {
    public static final String MOD_ID = "esradial";

    public EsRadial() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            org.esradial.client.RadialMenuClientApi.initialize();
            org.esradial.es.client.EsClientSessionRegistry.initialize();
            org.esradial.es.client.state.ClientBattlefieldView.ensureCleanupRegistered();
            org.esradial.es.client.ui.EsTextureCache.initializeSharedCleanup();
            org.esradial.es.client.ui.EsToastOverlay.initialize();
        });
    }
}
