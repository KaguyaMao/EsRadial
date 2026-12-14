package org.esradial.es.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 路径安全、LRU 权重缓存、反射句柄缓存与 UI 数学工具单元测试。
 */
final class EsCoreUtilTest {

    @Test
    void pathSafetyBlocksDirectoryTraversal(@TempDir Path root) {
        assertTrue(PathSafety.isSafeSingleSegment("map_01.json"));
        assertFalse(PathSafety.isSafeSingleSegment(".."));
        assertFalse(PathSafety.isSafeSingleSegment("../etc/passwd"));
        assertFalse(PathSafety.isSafeSingleSegment("a/b"));

        assertTrue(PathSafety.isSafeResourceSlug("vehicles/tank_01"));
        assertFalse(PathSafety.isSafeResourceSlug("../secret"));
        assertFalse(PathSafety.isSafeResourceSlug("/leading"));

        assertNotNull(PathSafety.resolveContained(root, "sub/file.nbt"));
        assertNull(PathSafety.resolveContained(root, "../../etc/passwd"));
    }

    @Test
    void weightedLruCacheEvictsEldestAndInvokesReleaseCallback() {
        List<String> evicted = new ArrayList<>();
        WeightedLruCache<String, String> cache = new WeightedLruCache<>(10, (k, v) -> evicted.add(k));

        cache.put("a", "1", 4);
        cache.put("b", "2", 4);
        // 访问 a 使其成为最新使用
        assertEquals("1", cache.get("a"));
        // 写入 c(4) 总重 12 > 10，应淘汰 b
        cache.put("c", "3", 4);

        assertEquals(List.of("b"), evicted);
        assertNull(cache.get("b"));
        assertEquals("1", cache.get("a"));
        assertEquals(8, cache.currentWeight());

        cache.clear();
        assertEquals(0, cache.size());
        assertEquals(3, evicted.size());
    }

    @Test
    void methodHandleCacheResolvesValidMembersAndCachesMisses() throws Throwable {
        MethodHandleCache cache = new MethodHandleCache();
        var mh = cache.findMethod("java.lang.String", "length");
        assertTrue(mh.isPresent());
        assertEquals(5, (int) mh.get().invokeExact("hello"));

        assertTrue(cache.findClass("org.nonexistent.GhostClass").isEmpty());
        assertTrue(cache.findMethod("java.lang.String", "noSuchMethod").isEmpty());
    }

    @Test
    void uiMathStripsFormattingFitsAspectAndTruncatesWithBinarySearch() {
        assertEquals("攻方胜出", UiMath.stripFormatting("§c§l攻方§a胜出"));
        assertEquals(0.0, UiMath.easeOutCubic(0.0), 1e-6);
        assertEquals(1.0, UiMath.easeOutCubic(1.0), 1e-6);

        UiMath.FitRect fit = UiMath.aspectFit(1600, 900, 10, 20, 160, 160);
        assertEquals(new UiMath.FitRect(10, 55, 160, 90), fit);

        String trimmed = UiMath.truncateWithEllipsis("ABCDEFGH", 50, s -> s.length() * 10);
        assertEquals("ABCD…", trimmed);
        assertEquals("ABC", UiMath.truncateWithEllipsis("ABC", 50, s -> s.length() * 10));
    }
}
