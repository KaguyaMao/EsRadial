package org.esradial.es.network;

import com.mojang.logging.LogUtils;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import org.esradial.es.net.SlidingWindowRateLimiter;
import org.slf4j.Logger;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * 强方向约束、内置服务端限流与自动主线程派发的 ES 统一网络通道包装器。
 *
 * <p>设计目标：</p>
 * <ul>
 *     <li>通过显式的 {@link #registerC2S} / {@link #registerS2C} 方法，编译期杜绝
 *     {@code NetworkDirection = UNSPECIFIED} 导致的客户端反向发送 S2C 包漏洞；</li>
 *     <li>所有 C2S 包统一自动校验 {@code sender != null} 并可选绑定 {@link SlidingWindowRateLimiter}；</li>
 *     <li>所有包仅由 Forge {@code consumerMainThread} 派发一次主线程，消除双次 {@code enqueueWork} 开销。</li>
 * </ul>
 */
public final class EsNetworkChannel {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final ResourceLocation channelName;
    private final String protocolVersion;
    private final SimpleChannel channel;
    private final Map<Integer, PacketMeta> registeredPackets = new LinkedHashMap<>();
    private final Map<Class<?>, SlidingWindowRateLimiter> rateLimiters = new LinkedHashMap<>();
    private int nextId = 0;

    /** 已注册数据包的元数据，可供自动化测试校验所有包均已显式锁定方向。 */
    public record PacketMeta(int id, Class<?> packetClass, NetworkDirection direction, boolean rateLimited) { }

    public EsNetworkChannel(ResourceLocation channelName, String protocolVersion) {
        this.channelName = Objects.requireNonNull(channelName, "channelName 不能为空");
        this.protocolVersion = Objects.requireNonNull(protocolVersion, "protocolVersion 不能为空");
        this.channel = NetworkRegistry.newSimpleChannel(
                channelName,
                () -> protocolVersion,
                protocolVersion::equals,
                protocolVersion::equals
        );
    }

    /**
     * 注册 C2S（客户端 -> 服务端）数据包，强制锁定 {@link NetworkDirection#PLAY_TO_SERVER}。
     */
    public <T> void registerC2S(
            Class<T> type,
            BiConsumer<T, FriendlyByteBuf> encoder,
            Function<FriendlyByteBuf, T> decoder,
            BiConsumer<T, ServerPlayer> serverHandler,
            @Nullable SlidingWindowRateLimiter rateLimiter
    ) {
        int id = nextId++;
        if (rateLimiter != null) {
            rateLimiters.put(type, rateLimiter);
        }
        channel.messageBuilder(type, id, NetworkDirection.PLAY_TO_SERVER)
                .encoder(encoder)
                .decoder(decoder)
                .consumerMainThread((msg, ctxSupplier) -> {
                    NetworkEvent.Context ctx = ctxSupplier.get();
                    ServerPlayer sender = ctx.getSender();
                    if (sender == null) {
                        return;
                    }
                    if (rateLimiter != null && !rateLimiter.tryAcquire(sender.getUUID())) {
                        LOGGER.debug("[{}] 拒绝玩家 {} 超频发送 {}", channelName, sender.getScoreboardName(), type.getSimpleName());
                        return;
                    }
                    serverHandler.accept(msg, sender);
                })
                .add();
        registeredPackets.put(id, new PacketMeta(id, type, NetworkDirection.PLAY_TO_SERVER, rateLimiter != null));
    }

    /**
     * 注册 S2C（服务端 -> 客户端）数据包，强制锁定 {@link NetworkDirection#PLAY_TO_CLIENT}，
     * 并使用 {@link DistExecutor} 隔离客户端逻辑以保证专用服务端安全。
     */
    public <T> void registerS2C(
            Class<T> type,
            BiConsumer<T, FriendlyByteBuf> encoder,
            Function<FriendlyByteBuf, T> decoder,
            Supplier<Consumer<T>> clientHandlerFactory
    ) {
        int id = nextId++;
        channel.messageBuilder(type, id, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(encoder)
                .decoder(decoder)
                .consumerMainThread((msg, ctxSupplier) ->
                        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> clientHandlerFactory.get().accept(msg)))
                .add();
        registeredPackets.put(id, new PacketMeta(id, type, NetworkDirection.PLAY_TO_CLIENT, false));
    }

    /** 向服务端发送 C2S 数据包。 */
    public void sendToServer(Object packet) {
        channel.sendToServer(packet);
    }

    /** 向单个玩家发送 S2C 数据包。 */
    public void sendToPlayer(ServerPlayer player, Object packet) {
        if (player != null) {
            channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
        }
    }

    /** 向所有在线玩家广播 S2C 数据包。 */
    public void sendToAll(Object packet) {
        channel.send(PacketDistributor.ALL.noArg(), packet);
    }

    /** 玩家离线时清理该通道下所有限流器中该玩家的记录，防止长期泄漏。 */
    public void clearPlayerRateLimits(UUID playerId) {
        for (SlidingWindowRateLimiter limiter : rateLimiters.values()) {
            limiter.clearPlayer(playerId);
        }
    }

    /** 清空通道下全部限流状态（回合结束/停服调用）。 */
    public void clearAllRateLimits() {
        for (SlidingWindowRateLimiter limiter : rateLimiters.values()) {
            limiter.clearAll();
        }
    }

    public SimpleChannel rawChannel() {
        return channel;
    }

    public String protocolVersion() {
        return protocolVersion;
    }

    public Map<Integer, PacketMeta> registeredPackets() {
        return Collections.unmodifiableMap(registeredPackets);
    }
}
