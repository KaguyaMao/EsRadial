package org.esradial.es.api;

import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * ES 系列跨模组类型安全服务定位中心（SPI 注册表）。
 *
 * <p>各模组在启动或客户端初始化阶段注册自己提供的服务实现，其余模组按接口类型获取，
 * 彻底消除跨模组字符串反射调用与接口漂移引发的运行时异常。</p>
 */
public final class EsServices {
    private static final ConcurrentHashMap<Class<?>, Object> REGISTRY = new ConcurrentHashMap<>();

    private EsServices() { }

    /** 注册或替换指定 SPI 接口的实现。 */
    public static <T> void register(Class<T> serviceType, T implementation) {
        Objects.requireNonNull(serviceType, "serviceType 不能为空");
        Objects.requireNonNull(implementation, "implementation 不能为空");
        if (!serviceType.isInstance(implementation)) {
            throw new IllegalArgumentException("实现类未实现接口: " + serviceType.getName());
        }
        REGISTRY.put(serviceType, implementation);
    }

    /** 仅当当前实现与 {@code expected} 一致时注销，避免覆盖其他实现。 */
    public static <T> void unregister(Class<T> serviceType, T expected) {
        if (serviceType != null && expected != null) {
            REGISTRY.remove(serviceType, expected);
        }
    }

    /** 按接口类型查找已注册服务。 */
    public static <T> Optional<T> find(Class<T> serviceType) {
        if (serviceType == null) {
            return Optional.empty();
        }
        Object impl = REGISTRY.get(serviceType);
        return serviceType.isInstance(impl) ? Optional.of(serviceType.cast(impl)) : Optional.empty();
    }

    /** 获取必选服务，未注册时抛出明确异常。 */
    public static <T> T require(Class<T> serviceType) {
        return find(serviceType).orElseThrow(
                () -> new IllegalStateException("所需 ES 服务尚未注册: " + serviceType.getName()));
    }

    /** 清空全部已注册服务（仅用于停服清理或单元测试隔离）。 */
    public static void clearAll() {
        REGISTRY.clear();
    }
}
