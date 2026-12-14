package org.esradial.es.client;

import com.mojang.logging.LogUtils;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.common.MinecraftForge;
import org.slf4j.Logger;

import java.util.List;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 客户端会话生命周期清理注册中心。
 *
 * <p>各 ES 模组将客户端静态缓存、状态与 GPU 纹理清理逻辑注册到此处，
 * 在退出服务器或切换世界时由单一入口保证 100% 清理，彻底消灭跨服状态残留与显存泄漏。</p>
 */
public final class EsClientSessionRegistry {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final List<Runnable> CLEANUP_HOOKS = new CopyOnWriteArrayList<>();
    private static volatile boolean initialized;

    private EsClientSessionRegistry() { }

    /** 初始化客户端登出事件监听（幂等）。 */
    public static synchronized void initialize() {
        if (initialized) {
            return;
        }
        initialized = true;
        MinecraftForge.EVENT_BUS.addListener(EsClientSessionRegistry::onClientLoggingOut);
    }

    /** 注册登出/切服清理回调。 */
    public static void registerCleanup(Runnable cleanupAction) {
        Objects.requireNonNull(cleanupAction, "cleanupAction 不能为空");
        CLEANUP_HOOKS.add(cleanupAction);
    }

    /** 手动触发所有清理回调（可供测试或重连重置调用）。 */
    public static void runAllCleanups() {
        for (Runnable hook : CLEANUP_HOOKS) {
            try {
                hook.run();
            } catch (Throwable error) {
                LOGGER.warn("[EsRadial] 执行客户端会话清理回调失败", error);
            }
        }
    }

    private static void onClientLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        runAllCleanups();
    }
}
