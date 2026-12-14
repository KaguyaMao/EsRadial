package org.esradial.es.network;

import net.minecraft.network.FriendlyByteBuf;
import org.esradial.es.net.CodecBounds;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * 面向 Forge {@link FriendlyByteBuf} 的强边界编解码工具。
 *
 * <p>所有字符串、集合、字节数组与坐标读取均在解码阶段强制校验上限与有限性，
 * 从根本上杜绝恶意数据包触发的 OOM 与解码异常。</p>
 */
public final class EsBufCodec {
    private EsBufCodec() { }

    public static void writeBoundedUtf(FriendlyByteBuf buf, String value, int maxLength) {
        String safe = value == null ? "" : (value.length() > maxLength ? value.substring(0, maxLength) : value);
        buf.writeUtf(safe, maxLength);
    }

    public static String readBoundedUtf(FriendlyByteBuf buf, int maxLength) {
        return buf.readUtf(maxLength);
    }

    public static int readBoundedCount(FriendlyByteBuf buf, int maxCount, String fieldName) {
        return CodecBounds.requireCount(buf.readVarInt(), maxCount, fieldName);
    }

    public static <T> void writeBoundedList(FriendlyByteBuf buf, List<T> items, int maxCount,
                                            BiConsumer<FriendlyByteBuf, T> elementWriter) {
        int limit = items == null ? 0 : Math.min(items.size(), maxCount);
        buf.writeVarInt(limit);
        for (int i = 0; i < limit; i++) {
            elementWriter.accept(buf, items.get(i));
        }
    }

    public static <T> List<T> readBoundedList(FriendlyByteBuf buf, int maxCount, String fieldName,
                                              Function<FriendlyByteBuf, T> elementReader) {
        int count = readBoundedCount(buf, maxCount, fieldName);
        List<T> result = new ArrayList<>(Math.min(count, 64));
        for (int i = 0; i < count; i++) {
            result.add(elementReader.apply(buf));
        }
        return result;
    }

    public static byte[] readBoundedByteArray(FriendlyByteBuf buf, int maxBytes) {
        return buf.readByteArray(maxBytes);
    }

    public static double readFiniteCoord(FriendlyByteBuf buf, String fieldName) {
        return CodecBounds.requireFiniteCoord(buf.readDouble(), fieldName);
    }

    public static <E extends Enum<E>> void writeEnum(FriendlyByteBuf buf, E value) {
        buf.writeVarInt(value.ordinal());
    }

    public static <E extends Enum<E>> E readEnum(FriendlyByteBuf buf, Class<E> enumType, String fieldName) {
        return CodecBounds.requireEnum(enumType, buf.readVarInt(), fieldName);
    }
}
