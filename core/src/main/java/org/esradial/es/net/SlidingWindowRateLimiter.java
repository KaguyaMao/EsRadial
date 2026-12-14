package org.esradial.es.net;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * 线程安全的每玩家滑动窗口速率限制器，支持离线清理与自动惰性回收防内存泄漏。
 */
public final class SlidingWindowRateLimiter {
    private static final int PRUNE_THRESHOLD = 2048;

    private final long windowMillis;
    private final int maxRequestsPerWindow;
    private final LongSupplier clockMillis;
    private final ConcurrentHashMap<UUID, Window> windows = new ConcurrentHashMap<>();

    public SlidingWindowRateLimiter(long windowMillis, int maxRequestsPerWindow) {
        this(windowMillis, maxRequestsPerWindow, System::currentTimeMillis);
    }

    public SlidingWindowRateLimiter(long windowMillis, int maxRequestsPerWindow, LongSupplier clockMillis) {
        if (windowMillis <= 0 || maxRequestsPerWindow <= 0) {
            throw new IllegalArgumentException("限流窗口与配额必须为正数");
        }
        this.windowMillis = windowMillis;
        this.maxRequestsPerWindow = maxRequestsPerWindow;
        this.clockMillis = clockMillis;
    }

    /**
     * 尝试为指定玩家消费 1 次配额；超限时返回 {@code false}。
     */
    public boolean tryAcquire(UUID playerId) {
        if (playerId == null) {
            return false;
        }
        long now = clockMillis.getAsLong();
        if (windows.size() > PRUNE_THRESHOLD) {
            pruneExpired(now);
        }
        boolean[] allowed = new boolean[1];
        windows.compute(playerId, (id, current) -> {
            if (current == null || now - current.windowStartMillis >= windowMillis) {
                allowed[0] = true;
                return new Window(now, 1);
            }
            if (current.count < maxRequestsPerWindow) {
                allowed[0] = true;
                return new Window(current.windowStartMillis, current.count + 1);
            }
            allowed[0] = false;
            return current;
        });
        return allowed[0];
    }

    /** 玩家离线时清理其限流状态。 */
    public void clearPlayer(UUID playerId) {
        if (playerId != null) {
            windows.remove(playerId);
        }
    }

    /** 清空全部玩家限流状态（回合重置/停服调用）。 */
    public void clearAll() {
        windows.clear();
    }

    public int trackedPlayerCount() {
        return windows.size();
    }

    private void pruneExpired(long now) {
        windows.entrySet().removeIf(entry -> now - entry.getValue().windowStartMillis >= windowMillis * 2);
    }

    private record Window(long windowStartMillis, int count) { }
}
