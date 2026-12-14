package org.esradial.es.util;

import java.nio.file.Path;
import java.util.regex.Pattern;

/**
 * 统一的文件路径段、资源标识白名单与防目录穿越工具。
 */
public final class PathSafety {
    private static final Pattern SAFE_SEGMENT = Pattern.compile("^[A-Za-z0-9._-]{1,64}$");
    private static final Pattern SAFE_RESOURCE_SLUG = Pattern.compile("^[a-z0-9][a-z0-9_/-]{0,127}$");

    private PathSafety() { }

    /** 校验单个文件/目录名不含路径分隔符、控制字符或相对跳转片段。 */
    public static boolean isSafeSingleSegment(String segment) {
        if (segment == null || segment.isEmpty() || ".".equals(segment) || "..".equals(segment)) {
            return false;
        }
        return SAFE_SEGMENT.matcher(segment).matches() && !segment.contains("..");
    }

    /** 校验 Minecraft 资源路径段（小写字母、数字、下划线、短横与正斜杠，不含 {@code ..}）。 */
    public static boolean isSafeResourceSlug(String slug) {
        if (slug == null || slug.isEmpty() || slug.contains("..") || slug.startsWith("/") || slug.endsWith("/")) {
            return false;
        }
        return SAFE_RESOURCE_SLUG.matcher(slug).matches();
    }

    /**
     * 将相对子路径安全解析到根目录下，若归一化后越界逃逸则返回 {@code null}。
     */
    public static Path resolveContained(Path rootDir, String relativePath) {
        if (rootDir == null || relativePath == null || relativePath.isBlank()) {
            return null;
        }
        if (relativePath.indexOf('\0') >= 0) {
            return null;
        }
        Path normalizedRoot = rootDir.toAbsolutePath().normalize();
        Path resolved = normalizedRoot.resolve(relativePath).normalize();
        return resolved.startsWith(normalizedRoot) ? resolved : null;
    }
}
