package org.esradial.es.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * 线程安全、按字节权重约束并支持淘汰释放回调的通用 LRU 缓存。
 *
 * <p>供服务端地图瓦片缓存、客户端动态纹理缓存与大厅预览缓存统一复用，
 * 确保内存与 GPU 显存存在明确上限并在淘汰或清空时正确释放底层资源。</p>
 */
public final class WeightedLruCache<K, V> {
    private final long maxWeight;
    private final BiConsumer<K, V> onEvict;
    private final LinkedHashMap<K, Entry<V>> map = new LinkedHashMap<>(32, 0.75f, true);
    private long currentWeight;

    public WeightedLruCache(long maxWeight) {
        this(maxWeight, (k, v) -> { });
    }

    public WeightedLruCache(long maxWeight, BiConsumer<K, V> onEvict) {
        if (maxWeight <= 0) {
            throw new IllegalArgumentException("缓存权重上限必须为正数: " + maxWeight);
        }
        this.maxWeight = maxWeight;
        this.onEvict = Objects.requireNonNull(onEvict, "onEvict 不能为空");
    }

    public synchronized V get(K key) {
        Entry<V> entry = map.get(key);
        return entry == null ? null : entry.value;
    }

    public synchronized boolean containsKey(K key) {
        return map.containsKey(key);
    }

    /**
     * 写入条目并按需淘汰最久未使用条目；若单个条目权重超过总上限，将直接拒存并触发释放回调。
     */
    public void put(K key, V value, long weight) {
        Objects.requireNonNull(key, "key 不能为空");
        Objects.requireNonNull(value, "value 不能为空");
        long safeWeight = Math.max(1L, weight);
        List<Map.Entry<K, V>> evicted = new ArrayList<>();

        synchronized (this) {
            if (safeWeight > maxWeight) {
                evicted.add(Map.entry(key, value));
            } else {
                Entry<V> previous = map.put(key, new Entry<>(value, safeWeight));
                if (previous != null) {
                    currentWeight -= previous.weight;
                    if (previous.value != value) {
                        evicted.add(Map.entry(key, previous.value));
                    }
                }
                currentWeight += safeWeight;

                var iterator = map.entrySet().iterator();
                while (currentWeight > maxWeight && iterator.hasNext()) {
                    var eldest = iterator.next();
                    if (eldest.getKey().equals(key) && map.size() == 1) {
                        break;
                    }
                    iterator.remove();
                    currentWeight -= eldest.getValue().weight;
                    evicted.add(Map.entry(eldest.getKey(), eldest.getValue().value));
                }
            }
        }

        // 在锁外执行释放回调，避免渲染/IO 回调导致死锁
        for (var item : evicted) {
            onEvict.accept(item.getKey(), item.getValue());
        }
    }

    /** 移除指定条目并在锁外触发释放回调。 */
    public V remove(K key) {
        Entry<V> removed;
        synchronized (this) {
            removed = map.remove(key);
            if (removed != null) {
                currentWeight -= removed.weight;
            }
        }
        if (removed != null) {
            onEvict.accept(key, removed.value);
            return removed.value;
        }
        return null;
    }

    /** 清空全部缓存并对每个旧条目触发释放回调。 */
    public void clear() {
        List<Map.Entry<K, V>> snapshot;
        synchronized (this) {
            snapshot = new ArrayList<>(map.size());
            for (var entry : map.entrySet()) {
                snapshot.add(Map.entry(entry.getKey(), entry.getValue().value));
            }
            map.clear();
            currentWeight = 0L;
        }
        for (var item : snapshot) {
            onEvict.accept(item.getKey(), item.getValue());
        }
    }

    public synchronized int size() {
        return map.size();
    }

    public synchronized long currentWeight() {
        return currentWeight;
    }

    public long maxWeight() {
        return maxWeight;
    }

    private record Entry<V>(V value, long weight) { }
}
