package org.esradial.es.net;

/**
 * ES 系列全网统一的数据包解码边界常量与防御校验工具。
 *
 * <p>在 Netty IO 线程反序列化前拦截负数长度、超大集合与非有限浮点坐标，
 * 防止恶意客户端通过畸形包引发 OOM 或解码器异常。</p>
 */
public final class CodecBounds {
    public static final int MAX_STRING_ID = 64;
    public static final int MAX_STRING_NAME = 128;
    public static final int MAX_STRING_TEXT = 1024;
    public static final int MAX_STRING_PAYLOAD = 512 * 1024;

    public static final int MAX_LIST_SMALL = 64;
    public static final int MAX_LIST_MEDIUM = 256;
    public static final int MAX_LIST_LARGE = 4096;

    public static final int MAX_BYTES_CHUNK = 2 * 1024 * 1024;
    public static final double MAX_WORLD_COORD = 30_000_000.0;
    public static final int MAX_VIEWPORT_DIMENSION = 16_384;

    private CodecBounds() { }

    /** 校验集合或数组元素数量位于 {@code [0, maxInclusive]} 区间内。 */
    public static int requireCount(int count, int maxInclusive, String fieldName) {
        if (count < 0 || count > maxInclusive) {
            throw new IllegalArgumentException(fieldName + " 数量越界: " + count + " (允许 0.." + maxInclusive + ")");
        }
        return count;
    }

    /** 校验字符串长度上限（非空且不超限）。 */
    public static String requireString(String value, int maxLength, String fieldName) {
        if (value == null) {
            return "";
        }
        if (value.length() > maxLength) {
            throw new IllegalArgumentException(fieldName + " 长度超限: " + value.length() + " > " + maxLength);
        }
        return value;
    }

    /** 校验世界坐标为有限值且不超出 Minecraft 世界合法范围。 */
    public static double requireFiniteCoord(double value, String fieldName) {
        if (!Double.isFinite(value) || Math.abs(value) > MAX_WORLD_COORD) {
            throw new IllegalArgumentException(fieldName + " 世界坐标非法: " + value);
        }
        return value;
    }

    /** 校验数值为有限值且落在指定闭区间内。 */
    public static double requireFiniteRange(double value, double min, double max, String fieldName) {
        if (!Double.isFinite(value) || value < min || value > max) {
            throw new IllegalArgumentException(fieldName + " 数值越界: " + value + " (允许 " + min + ".." + max + ")");
        }
        return value;
    }

    /** 校验屏幕视口宽高为正且不超过安全上限，防止视口放大攻击。 */
    public static int requireViewportSize(int pixels, String fieldName) {
        if (pixels <= 0 || pixels > MAX_VIEWPORT_DIMENSION) {
            throw new IllegalArgumentException(fieldName + " 视口尺寸非法: " + pixels);
        }
        return pixels;
    }

    /** 按枚举序号安全还原枚举常量，防止越界抛出裸 {@link ArrayIndexOutOfBoundsException}。 */
    public static <E extends Enum<E>> E requireEnum(Class<E> enumType, int ordinal, String fieldName) {
        E[] constants = enumType.getEnumConstants();
        if (ordinal < 0 || ordinal >= constants.length) {
            throw new IllegalArgumentException(fieldName + " 枚举序号越界: " + ordinal);
        }
        return constants[ordinal];
    }
}
