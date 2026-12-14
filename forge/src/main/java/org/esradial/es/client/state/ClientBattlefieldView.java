package org.esradial.es.client.state;

import org.esradial.es.api.TacticalSnapshot;
import org.esradial.es.api.VoiceSpeakerSink;
import org.esradial.es.client.EsClientSessionRegistry;
import org.esradial.es.model.MatchPhaseKey;
import org.esradial.es.model.ObjectiveModeKey;
import org.esradial.es.model.TeamSide;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * ES 系列客户端共享单一数据源（SSOT）。
 *
 * <p>Espetro 在收到权威同步包后更新本视图，EsPoints / EsVoice / EsICO 直接读取不可变字段，
 * 避免多模组维护彼此漂移的本地副本或重复下发相同状态。</p>
 */
public final class ClientBattlefieldView {
    private static volatile MatchPhaseKey phase = MatchPhaseKey.LOBBY;
    @Nullable
    private static volatile TeamSide localTeam;
    private static volatile int localSquadId = -1;
    private static volatile boolean localSquadLeader;
    private static volatile boolean localCommander;
    private static volatile ObjectiveModeKey objectiveMode = ObjectiveModeKey.AAS;
    private static volatile int attackTickets;
    private static volatile int defendTickets;
    private static volatile TacticalSnapshot snapshot = TacticalSnapshot.EMPTY;
    private static volatile List<VoiceSpeakerSink.SpeakerEntry> activeSpeakers = List.of();
    private static volatile boolean cleanupRegistered;

    private ClientBattlefieldView() { }

    public static synchronized void ensureCleanupRegistered() {
        if (!cleanupRegistered) {
            cleanupRegistered = true;
            EsClientSessionRegistry.registerCleanup(ClientBattlefieldView::reset);
        }
    }

    public static void reset() {
        phase = MatchPhaseKey.LOBBY;
        localTeam = null;
        localSquadId = -1;
        localSquadLeader = false;
        localCommander = false;
        objectiveMode = ObjectiveModeKey.AAS;
        attackTickets = 0;
        defendTickets = 0;
        snapshot = TacticalSnapshot.EMPTY;
        activeSpeakers = List.of();
    }

    public static MatchPhaseKey phase() { return phase; }
    public static void setPhase(MatchPhaseKey value) { phase = value == null ? MatchPhaseKey.LOBBY : value; }

    @Nullable
    public static TeamSide localTeam() { return localTeam; }
    public static void setLocalTeam(@Nullable TeamSide value) { localTeam = value; }

    public static int localSquadId() { return localSquadId; }
    public static boolean localSquadLeader() { return localSquadLeader; }
    public static boolean localCommander() { return localCommander; }

    public static void updateLocalRole(int squadId, boolean squadLeader, boolean commander) {
        localSquadId = squadId;
        localSquadLeader = squadLeader;
        localCommander = commander;
    }

    public static ObjectiveModeKey objectiveMode() { return objectiveMode; }
    public static void setObjectiveMode(ObjectiveModeKey value) {
        objectiveMode = value == null ? ObjectiveModeKey.AAS : value;
    }

    public static int attackTickets() { return attackTickets; }
    public static int defendTickets() { return defendTickets; }

    public static void setTickets(int attack, int defend) {
        attackTickets = Math.max(0, attack);
        defendTickets = Math.max(0, defend);
    }

    public static TacticalSnapshot snapshot() { return snapshot; }
    public static void setSnapshot(TacticalSnapshot value) {
        snapshot = value == null ? TacticalSnapshot.EMPTY : value;
    }

    public static List<VoiceSpeakerSink.SpeakerEntry> activeSpeakers() { return activeSpeakers; }
    public static void setActiveSpeakers(List<VoiceSpeakerSink.SpeakerEntry> entries) {
        activeSpeakers = entries == null ? List.of() : List.copyOf(entries);
    }

    /** 快捷判断指定载具 UUID 是否为当前已知的己方载具。 */
    public static boolean isFriendlyVehicle(UUID entityId) {
        if (entityId == null) {
            return false;
        }
        for (TacticalSnapshot.FriendlyVehiclePoint v : snapshot.vehicles()) {
            if (entityId.equals(v.id())) {
                return true;
            }
        }
        return false;
    }
}
