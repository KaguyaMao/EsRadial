package org.esradial.es.api;

import org.esradial.es.model.TeamSide;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * 跨模组共享的不可变战场战术快照（单一数据源 DTO）。
 *
 * <p>由 Espetro 增量维护并通过版本号 {@code revision} 驱动脏检查，
 * 供 EsPoints 战术地图与客户端 HUD 直接消费，彻底消除双通道重复同步。</p>
 */
public record TacticalSnapshot(
        long sessionId,
        long revision,
        List<MainBasePoint> mainBases,
        List<BastionPoint> bastions,
        List<SupplyStationPoint> supplyStations,
        List<FixedWeaponPoint> fixedWeapons,
        List<FriendlyVehiclePoint> vehicles
) {
    public static final TacticalSnapshot EMPTY = new TacticalSnapshot(
            0L, 0L, List.of(), List.of(), List.of(), List.of(), List.of());

    public TacticalSnapshot {
        mainBases = mainBases == null ? List.of() : List.copyOf(mainBases);
        bastions = bastions == null ? List.of() : List.copyOf(bastions);
        supplyStations = supplyStations == null ? List.of() : List.copyOf(supplyStations);
        fixedWeapons = fixedWeapons == null ? List.of() : List.copyOf(fixedWeapons);
        vehicles = vehicles == null ? List.of() : List.copyOf(vehicles);
    }

    public record MainBasePoint(TeamSide team, String label, double x, double y, double z, boolean primary) { }

    public record BastionPoint(
            UUID id,
            TeamSide team,
            String kind,
            double x,
            double y,
            double z,
            int construction,
            int ammunition,
            boolean active,
            int buildRadius,
            int exclusionRadius,
            int squadId
    ) { }

    public record SupplyStationPoint(UUID id, TeamSide team, double x, double y, double z, int radius) { }

    public record FixedWeaponPoint(
            UUID id,
            TeamSide team,
            String fortificationId,
            String displayName,
            @Nullable String mapIcon,
            double x,
            double y,
            double z
    ) { }

    public record FriendlyVehiclePoint(
            UUID id,
            TeamSide team,
            String typeId,
            String displayName,
            @Nullable String mapIcon,
            double x,
            double y,
            double z,
            float yaw,
            int squadId,
            int passengerCount,
            boolean loaded
    ) { }
}
