package org.esradial.es.api.event;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.Event;
import org.esradial.es.model.Bounds2D;
import org.esradial.es.model.StaminaProfile;

import javax.annotation.Nullable;
import java.nio.file.Path;

/**
 * 动态战场生命周期事件（由 Espetro 发布，EsPoints / EsWeather / EsVoice / EsICO 统一订阅）。
 */
public abstract class EsBattlefieldEvent extends Event {
    private final String mapId;
    private final ResourceKey<Level> dimension;
    private final long sessionId;

    protected EsBattlefieldEvent(String mapId, ResourceKey<Level> dimension, long sessionId) {
        this.mapId = mapId;
        this.dimension = dimension;
        this.sessionId = sessionId;
    }

    public String mapId() {
        return mapId;
    }

    public ResourceKey<Level> dimension() {
        return dimension;
    }

    public long sessionId() {
        return sessionId;
    }

    /** 战场副本就绪并激活时触发。 */
    public static final class Activated extends EsBattlefieldEvent {
        private final long objectiveSeed;
        private final Path esConfigDir;
        @Nullable
        private final Bounds2D bounds;
        private final StaminaProfile staminaProfile;

        public Activated(String mapId, ResourceKey<Level> dimension, long sessionId,
                         long objectiveSeed, Path esConfigDir,
                         @Nullable Bounds2D bounds, StaminaProfile staminaProfile) {
            super(mapId, dimension, sessionId);
            this.objectiveSeed = objectiveSeed;
            this.esConfigDir = esConfigDir;
            this.bounds = bounds;
            this.staminaProfile = staminaProfile == null ? StaminaProfile.DEFAULT : staminaProfile;
        }

        public long objectiveSeed() {
            return objectiveSeed;
        }

        public Path esConfigDir() {
            return esConfigDir;
        }

        @Nullable
        public Bounds2D bounds() {
            return bounds;
        }

        public StaminaProfile staminaProfile() {
            return staminaProfile;
        }
    }

    /** 战场副本卸载或回合清理时触发。 */
    public static final class Cleared extends EsBattlefieldEvent {
        public Cleared(String mapId, ResourceKey<Level> dimension, long sessionId) {
            super(mapId, dimension, sessionId);
        }
    }
}
