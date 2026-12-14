package org.esradial.es.api;

import net.minecraft.server.level.ServerPlayer;

/**
 * 服务端火力支援战术选点与覆盖区广播 SPI。
 *
 * <p>由 EsPoints 在服务端注册实现，由 Espetro 的 {@code CommanderSkillManager} 直接调用，
 * 消除跨模组反射并保证接口演进时的编译期强类型校验。</p>
 */
public interface ArtillerySupportService {

    /** 通知指定指挥官客户端打开战术选点地图（{@code targetMode} 为 {@code "point"} 或 {@code "line"}）。 */
    boolean openTargetMap(ServerPlayer commander, String targetMode);

    /** 向指定阵营客户端广播炮击覆盖区（{@code kind} 为 {@code "circle"} 或 {@code "line"}）。 */
    void broadcastArtilleryZone(String team, String kind,
                                double x, double z, double endX, double endZ,
                                double radius, String icon, String dimensionId, long durationMillis);
}
