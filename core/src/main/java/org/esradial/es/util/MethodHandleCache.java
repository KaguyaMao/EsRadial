package org.esradial.es.util;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 带负缓存的安全反射句柄缓存，用于替代散落各处的高频 {@code Class.forName / getMethod}。
 *
 * <p>缺失的类或方法在首次探测失败后即缓存为 {@link Optional#empty()}，彻底杜绝热路径每 tick/每帧
 * 重复扫描类加载器与抛出异常栈的性能灾难。</p>
 */
public final class MethodHandleCache {
    private static final MethodHandles.Lookup LOOKUP = MethodHandles.lookup();
    private final ConcurrentHashMap<String, Optional<Class<?>>> classes = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<MemberKey, Optional<MethodHandle>> methods = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<FieldKey, Optional<MethodHandle>> fieldGetters = new ConcurrentHashMap<>();

    /** 解析并缓存类对象（含失败负缓存）。 */
    public Optional<Class<?>> findClass(String className) {
        if (className == null || className.isBlank()) {
            return Optional.empty();
        }
        return classes.computeIfAbsent(className, name -> {
            try {
                return Optional.of(Class.forName(name, false, MethodHandleCache.class.getClassLoader()));
            } catch (Throwable ignored) {
                return Optional.empty();
            }
        });
    }

    /** 查找并缓存指定类上的公开或声明方法句柄（含失败负缓存）。 */
    public Optional<MethodHandle> findMethod(String className, String methodName, Class<?>... parameterTypes) {
        MemberKey key = new MemberKey(className, methodName, Arrays.asList(parameterTypes));
        return methods.computeIfAbsent(key, k -> findClass(className).flatMap(owner -> {
            try {
                Method method;
                try {
                    method = owner.getMethod(methodName, parameterTypes);
                } catch (NoSuchMethodException e) {
                    method = owner.getDeclaredMethod(methodName, parameterTypes);
                }
                method.setAccessible(true);
                return Optional.of(LOOKUP.unreflect(method));
            } catch (Throwable ignored) {
                return Optional.empty();
            }
        }));
    }

    /** 查找并缓存指定类上的字段读取句柄（含失败负缓存）。 */
    public Optional<MethodHandle> findFieldGetter(String className, String fieldName) {
        FieldKey key = new FieldKey(className, fieldName);
        return fieldGetters.computeIfAbsent(key, k -> findClass(className).flatMap(owner -> {
            try {
                Field field;
                try {
                    field = owner.getField(fieldName);
                } catch (NoSuchFieldException e) {
                    field = owner.getDeclaredField(fieldName);
                }
                field.setAccessible(true);
                return Optional.of(LOOKUP.unreflectGetter(field));
            } catch (Throwable ignored) {
                return Optional.empty();
            }
        }));
    }

    /** 清空全部缓存（通常用于单元测试隔离）。 */
    public void clear() {
        classes.clear();
        methods.clear();
        fieldGetters.clear();
    }

    private record MemberKey(String className, String methodName, java.util.List<Class<?>> params) { }

    private record FieldKey(String className, String fieldName) { }
}
