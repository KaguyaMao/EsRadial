package org.esradial.es.model;

/**
 * 工事蓝图空间变换规范（锚点 + 90° 顺时针旋转步数 + 镜像轴）。
 *
 * <p>严格对齐原版 Minecraft {@code StructureTemplate.transform} 的“先镜像、后旋转”顺序，
 * 保证 Create 蓝图全息预览坐标与服务端落地坐标在所有旋转/镜像组合下完全一致。</p>
 */
public record FortificationTransformSpec(
        int anchorX,
        int anchorY,
        int anchorZ,
        int rotationSteps,
        MirrorAxis mirror
) {
    /** 对应原版 {@code Mirror} 的纯 Java 镜像轴定义。 */
    public enum MirrorAxis {
        NONE,
        LEFT_RIGHT,
        FRONT_BACK
    }

    /** 整型三维点，供纯逻辑计算与单元测试使用。 */
    public record IntVec3(int x, int y, int z) { }

    public FortificationTransformSpec {
        rotationSteps = Math.floorMod(rotationSteps, 4);
        mirror = mirror == null ? MirrorAxis.NONE : mirror;
    }

    /**
     * 将结构模板局部坐标按原版规则（先镜像，再绕原点顺时针旋转）映射至世界坐标。
     *
     * <p>与 {@code StructureTemplate.calculateRelativePosition} 一致：
     * {@code LEFT_RIGHT} 翻转 Z 轴（{@code -z}），{@code FRONT_BACK} 翻转 X 轴（{@code -x}）；
     * 随后顺时针旋转 {@code rotationSteps * 90°}。</p>
     */
    public IntVec3 transformLocal(int localX, int localY, int localZ) {
        int mx = mirror == MirrorAxis.FRONT_BACK ? -localX : localX;
        int mz = mirror == MirrorAxis.LEFT_RIGHT ? -localZ : localZ;

        int rx;
        int rz;
        switch (rotationSteps) {
            case 1 -> {
                // 顺时针 90° (CLOCKWISE_90): (x, z) -> (-z, x)
                rx = -mz;
                rz = mx;
            }
            case 2 -> {
                // 180° (CLOCKWISE_180): (x, z) -> (-x, -z)
                rx = -mx;
                rz = -mz;
            }
            case 3 -> {
                // 逆时针 90° (COUNTERCLOCKWISE_90): (x, z) -> (z, -x)
                rx = mz;
                rz = -mx;
            }
            default -> {
                rx = mx;
                rz = mz;
            }
        }
        return new IntVec3(anchorX + rx, anchorY + localY, anchorZ + rz);
    }

    /**
     * 对连续小数坐标（如实体相对偏移）执行相同的镜像与旋转映射。
     */
    public double[] transformLocalExact(double localX, double localY, double localZ) {
        double mx = mirror == MirrorAxis.FRONT_BACK ? -localX : localX;
        double mz = mirror == MirrorAxis.LEFT_RIGHT ? -localZ : localZ;
        double rx;
        double rz;
        switch (rotationSteps) {
            case 1 -> {
                rx = -mz;
                rz = mx;
            }
            case 2 -> {
                rx = -mx;
                rz = -mz;
            }
            case 3 -> {
                rx = mz;
                rz = -mx;
            }
            default -> {
                rx = mx;
                rz = mz;
            }
        }
        return new double[]{anchorX + rx, anchorY + localY, anchorZ + rz};
    }

    /** 返回顺时针附加一次 90° 旋转的新变换。 */
    public FortificationTransformSpec rotateClockwise() {
        return new FortificationTransformSpec(anchorX, anchorY, anchorZ, (rotationSteps + 1) & 3, mirror);
    }
}
