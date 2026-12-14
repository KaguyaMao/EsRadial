package org.esradial.es.net;

import org.junit.jupiter.api.Test;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 网络编解码边界与双限流器单元测试。
 */
final class EsCoreNetTest {

    @Test
    void codecBoundsRejectsMalformedOrOversizedValues() {
        assertEquals(16, CodecBounds.requireCount(16, 64, "items"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireCount(-1, 64, "items"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireCount(65, 64, "items"));

        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireFiniteCoord(Double.NaN, "x"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireFiniteCoord(Double.POSITIVE_INFINITY, "x"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireFiniteCoord(40_000_000.0, "x"));

        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireViewportSize(0, "w"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireViewportSize(100_000, "w"));

        assertEquals(SampleEnum.B, CodecBounds.requireEnum(SampleEnum.class, 1, "action"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireEnum(SampleEnum.class, -1, "action"));
        assertThrows(IllegalArgumentException.class, () -> CodecBounds.requireEnum(SampleEnum.class, 2, "action"));
    }

    @Test
    void slidingWindowRateLimiterEnforcesQuotaAndResetsAfterWindow() {
        AtomicLong clock = new AtomicLong(1_000L);
        SlidingWindowRateLimiter limiter = new SlidingWindowRateLimiter(1_000L, 2, clock::get);
        UUID player = UUID.randomUUID();

        assertTrue(limiter.tryAcquire(player));
        assertTrue(limiter.tryAcquire(player));
        assertFalse(limiter.tryAcquire(player));

        clock.addAndGet(1_000L);
        assertTrue(limiter.tryAcquire(player));

        limiter.clearPlayer(player);
        assertEquals(0, limiter.trackedPlayerCount());
    }

    @Test
    void tokenBucketRateLimiterRefillsOverTime() {
        AtomicLong nanos = new AtomicLong(0L);
        TokenBucketRateLimiter limiter = new TokenBucketRateLimiter(10.0, 20.0, nanos::get);
        UUID player = UUID.randomUUID();

        assertTrue(limiter.tryConsume(player, 15.0));
        assertFalse(limiter.tryConsume(player, 10.0));

        // 经过 0.5 秒补充 5 令牌，总额恢复至 10.0
        nanos.addAndGet(500_000_000L);
        assertTrue(limiter.tryConsume(player, 10.0));
    }

    private enum SampleEnum { A, B }
}
