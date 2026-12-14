package org.esradial.es.api.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;
import org.esradial.es.model.TeamSide;

import javax.annotation.Nullable;

/**
 * 玩家所属作战阵营变更事件（由 Espetro 触发，EsPoints 与 EsVoice 即时同步视野与语音频道）。
 */
public final class EsPlayerTeamChangedEvent extends Event {
    private final ServerPlayer player;
    @Nullable
    private final TeamSide previousTeam;
    @Nullable
    private final TeamSide currentTeam;

    public EsPlayerTeamChangedEvent(ServerPlayer player,
                                    @Nullable TeamSide previousTeam,
                                    @Nullable TeamSide currentTeam) {
        this.player = player;
        this.previousTeam = previousTeam;
        this.currentTeam = currentTeam;
    }

    public ServerPlayer player() {
        return player;
    }

    @Nullable
    public TeamSide previousTeam() {
        return previousTeam;
    }

    @Nullable
    public TeamSide currentTeam() {
        return currentTeam;
    }
}
