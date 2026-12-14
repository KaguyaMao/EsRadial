package org.esradial.es.model;

/**
 * 世界 XZ 平面不可变矩形边界值对象。
 *
 * <p>统一提供矩形与外接圆判定逻辑，供地图投影与天气区域（如 EsWeather 雷雪暴）双端保持一致语义。</p>
 */
public record Bounds2D(double minX, double minZ, double maxX, double maxZ) {
    public Bounds2D {
        if (!Double.isFinite(minX) || !Double.isFinite(minZ)
                || !Double.isFinite(maxX) || !Double.isFinite(maxZ)) {
            throw new IllegalArgumentException("边界坐标必须为有限数值");
        }
        double loX = Math.min(minX, maxX);
        double hiX = Math.max(minX, maxX);
        double loZ = Math.min(minZ, maxZ);
        double hiZ = Math.max(minZ, maxZ);
        minX = loX;
        maxX = hiX;
        minZ = loZ;
        maxZ = hiZ;
    }

    public double width() {
        return maxX - minX;
    }

    public double depth() {
        return maxZ - minZ;
    }

    public double centerX() {
        return (minX + maxX) * 0.5;
    }

    public double centerZ() {
        return (minZ + maxZ) * 0.5;
    }

    /** 返回覆盖整个矩形的最小外接圆半径。 */
    public double circumRadius() {
        return Math.hypot(width() * 0.5, depth() * 0.5);
    }

    /** 判断坐标是否位于矩形闭区间内。 */
    public boolean containsRect(double x, double z) {
        return Double.isFinite(x) && Double.isFinite(z)
                && x >= minX && x <= maxX && z >= minZ && z <= maxZ;
    }

    /** 判断坐标是否位于矩形外接圆内（与 Simple Clouds 圆形云区对齐）。 */
    public boolean containsCircumcircle(double x, double z) {
        if (!Double.isFinite(x) || !Double.isFinite(z)) {
            return false;
        }
        double dx = x - centerX();
        double dz = z - centerZ();
        double radius = circumRadius();
        return dx * dx + dz * dz <= radius * radius;
    }
}
