package org.esradial.es.api.event;

import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.eventbus.api.Event;
import org.esradial.es.model.TeamSide;

import javax.annotation.Nullable;
import java.util.List;

/**
 * 占点攻防核心领域事件，由 EsPoints 发布、Espetro 监听。
 *
 * <p>彻底取代原 Espetro 注入 EsPoints 内部的 3 个 {@code @Pseudo} Mixin
 * （{@code CapturePointAudioMixin}、{@code CapturePointNeutralizedAudioMixin}、{@code ContestedScoringMixin}）。</p>
 */
public abstract class EsObjectiveEvent extends Event {
    private final String pointName;

    protected EsObjectiveEvent(String pointName) {
        this.pointName = pointName;
    }

    public String pointName() {
        return pointName;
    }

    /** 据点被某一方完全占领时触发。 */
    public static final class Captured extends EsObjectiveEvent {
        private final TeamSide owner;
        @Nullable
        private final TeamSide previousOwner;

        public Captured(String pointName, TeamSide owner, @Nullable TeamSide previousOwner) {
            super(pointName);
            this.owner = owner;
            this.previousOwner = previousOwner;
        }

        public TeamSide owner() {
            return owner;
        }

        @Nullable
        public TeamSide previousOwner() {
            return previousOwner;
        }
    }

    /** 据点被打至中立态时触发。 */
    public static final class Neutralized extends EsObjectiveEvent {
        @Nullable
        private final TeamSide previousOwner;
        @Nullable
        private final TeamSide aggressor;

        public Neutralized(String pointName, @Nullable TeamSide previousOwner, @Nullable TeamSide aggressor) {
            super(pointName);
            this.previousOwner = previousOwner;
            this.aggressor = aggressor;
        }

        @Nullable
        public TeamSide previousOwner() {
            return previousOwner;
        }

        @Nullable
        public TeamSide aggressor() {
            return aggressor;
        }
    }

    /** 据点处于争夺态的周期积分脉冲事件。 */
    public static final class ContestedTick extends EsObjectiveEvent {
        private final List<ServerPlayer> playersInZone;
        private final int elapsedTicks;

        public ContestedTick(String pointName, List<ServerPlayer> playersInZone, int elapsedTicks) {
            super(pointName);
            this.playersInZone = playersInZone == null ? List.of() : List.copyOf(playersInZone);
            this.elapsedTicks = elapsedTicks;
        }

        public List<ServerPlayer> playersInZone() {
            return playersInZone;
        }

        public int elapsedTicks() {
            return elapsedTicks;
        }
    }

    /** AAS 整批据点全部占领推进时触发（用于解锁抢滩前哨与增援票数）。 */
    public static final class BatchCompleted extends EsObjectiveEvent {
        private final int completedBatch;
        private final TeamSide capturer;

        public BatchCompleted(int completedBatch, TeamSide capturer) {
            super("batch_" + completedBatch);
            this.completedBatch = completedBatch;
            this.capturer = capturer;
        }

        public int completedBatch() {
            return completedBatch;
        }

        public TeamSide capturer() {
            return capturer;
        }
    }

    /** 占点攻防达成终局胜利时触发（由 Espetro 统一决定是否结算回合）。 */
    public static final class Victory extends EsObjectiveEvent {
        private final TeamSide winner;
        private final boolean loopMode;

        public Victory(TeamSide winner, boolean loopMode) {
            super("victory");
            this.winner = winner;
            this.loopMode = loopMode;
        }

        public TeamSide winner() {
            return winner;
        }

        /** 为 {@code true} 时表示占点模式配置为循环演练，Espetro 不应强行结束对局。 */
        public boolean isLoopMode() {
            return loopMode;
        }
    }
}
