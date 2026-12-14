package org.esradial.es.api.event;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import org.esradial.es.model.TeamSide;

import java.util.UUID;

/**
 * FOB 兵站（Radio / HAB）建造与摧毁生命周期事件。
 */
public abstract class EsBastionEvent extends Event {
    private final UUID bastionId;
    private final TeamSide team;
    private final String kind;
    private final ResourceKey<Level> dimension;
    private final BlockPos pos;

    protected EsBastionEvent(UUID bastionId, TeamSide team, String kind,
                             ResourceKey<Level> dimension, BlockPos pos) {
        this.bastionId = bastionId;
        this.team = team;
        this.kind = kind;
        this.dimension = dimension;
        this.pos = pos;
    }

    public UUID bastionId() { return bastionId; }
    public TeamSide team() { return team; }
    public String kind() { return kind; }
    public ResourceKey<Level> dimension() { return dimension; }
    public BlockPos pos() { return pos; }

    public static final class Built extends EsBastionEvent {
        public Built(UUID bastionId, TeamSide team, String kind, ResourceKey<Level> dimension, BlockPos pos) {
            super(bastionId, team, kind, dimension, pos);
        }
    }

    public static final class Destroyed extends EsBastionEvent {
        private final boolean friendlyDismantle;

        public Destroyed(UUID bastionId, TeamSide team, String kind,
                         ResourceKey<Level> dimension, BlockPos pos, boolean friendlyDismantle) {
            super(bastionId, team, kind, dimension, pos);
            this.friendlyDismantle = friendlyDismantle;
        }

        public boolean isFriendlyDismantle() {
            return friendlyDismantle;
        }
    }
}
