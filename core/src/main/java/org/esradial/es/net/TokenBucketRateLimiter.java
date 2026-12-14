package org.esradial.es.net;

import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * 线程安全的令牌桶带宽/频次限制器，支持单玩家与全局双重配额约束。
 */
public final class TokenBucketRateLimiter {
    private final double refillPerSecond;
    private final double capacity;
    private final LongSupplier clockNanos;
    private final ConcurrentHashMap<UUID, Bucket> buckets = new ConcurrentHashMap<>();

    public TokenBucketRateLimiter(double refillPerSecond, double capacity) {
        this(refillPerSecond, capacity, System::nanoTime);
    }

    public TokenBucketRateLimiter(double refillPerSecond, double capacity, LongSupplier clockNanos) {
        if (refillPerSecond <= 0 || capacity <= 0) {
            throw new IllegalArgumentException("令牌速率与桶容量必须为正数");
        }
        this.refillPerSecond = refillPerSecond;
        this.capacity = capacity;
        this.clockNanos = clockNanos;
    }

    /**
     * 尝试消耗指定成本的令牌；余额不足返回 {@code false}。
     */
    public boolean tryConsume(UUID key, double cost) {
        if (key == null || !Double.isFinite(cost) || cost < 0) {
            return false;
        }
        long now = clockNanos.getAsLong();
        boolean[] granted = new boolean[1];
        buckets.compute(key, (id, existing) -> {
            double available;
            if (existing == null) {
                available = capacity;
            } else {
                double elapsedSec = Math.max(0.0, (now - existing.lastRefillNanos) / 1_000_000_000.0);
                available = Math.min(capacity, existing.tokens + elapsedSec * refillPerSecond);
            }
            if (available >= cost) {
                granted[0] = true;
                return new Bucket(available - cost, now);
            }
            granted[0] = false;
            return new Bucket(available, now);
        });
        return granted[0];
    }

    public void clear(UUID key) {
        if (key != null) {
            buckets.remove(key);
        }
    }

    public void clearAll() {
        buckets.clear();
    }

    private record Bucket(double tokens, long lastRefillNanos) { }
}
