package org.esradial.es.api.event;

import net.minecraftforge.eventbus.api.Event;
import org.esradial.es.model.MatchPhaseKey;

/**
 * 对局阶段切换事件（服务端总线广播）。
 */
public final class EsMatchPhaseEvent extends Event {
    private final MatchPhaseKey previous;
    private final MatchPhaseKey current;

    public EsMatchPhaseEvent(MatchPhaseKey previous, MatchPhaseKey current) {
        this.previous = previous;
        this.current = current;
    }

    public MatchPhaseKey previous() {
        return previous;
    }

    public MatchPhaseKey current() {
        return current;
    }
}
