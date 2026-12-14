package org.esradial.es.api;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.esradial.es.model.MatchPhaseKey;
import org.esradial.es.model.ObjectiveModeKey;
import org.esradial.es.model.StaminaProfile;
import org.esradial.es.model.TeamSide;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * 服务端对局上下文 SPI，由 Espetro 注册实现，供 EsPoints / EsVoice / EsICO / EsWeather 统一查询。
 */
public interface MatchContextService {

    /** 返回当前对局阶段键。 */
    MatchPhaseKey currentPhase();

    /** 返回当前活跃战场维度，未激活时返回 {@code null}。 */
    @Nullable
    ResourceKey<Level> activeBattlefieldDimension();

    /** 返回当前活跃战场 {@link ServerLevel}，未加载时返回 {@code null}。 */
    @Nullable
    ServerLevel activeBattlefieldLevel(MinecraftServer server);

    /** 返回当前战场会话单调递增 ID。 */
    long battlefieldSessionId();

    /** 查询玩家所属阵营；未分阵营或旁观返回 {@code null}。 */
    @Nullable
    TeamSide playerTeam(UUID playerId);

    /** 查询玩家小队编号；未加入小队返回 {@code -1}。 */
    int playerSquadId(UUID playerId);

    /** 判断玩家是否为小队队长。 */
    boolean isSquadLeader(UUID playerId);

    /** 判断玩家是否为阵营指挥官。 */
    boolean isCommander(UUID playerId);

    /** 判断玩家当前是否拥有标点权限（含载具座位限制仲裁）。 */
    boolean canPlacePing(ServerPlayer player);

    /** 返回当前活跃地图的体力配置快照；大厅态默认返回 {@link StaminaProfile#DISABLED}。 */
    StaminaProfile activeStaminaProfile();

    /** 增减指定阵营兵力票数，由目标占领/战线推进调用。 */
    void modifyTeamTickets(TeamSide side, int delta, String reason);

    /** 通知目标模式解析完成（由 EsPoints 解析 AAS/RAAS 后回传）。 */
    void notifyResolvedObjectiveMode(ObjectiveModeKey mode, @Nullable String laneId);
}
