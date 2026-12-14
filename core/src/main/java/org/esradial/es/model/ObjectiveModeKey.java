package org.esradial.es.model;

import java.util.Locale;

/**
 * 占点攻防目标模式枚举。
 */
public enum ObjectiveModeKey {
    /** 经典批次推线（攻防模式）。 */
    AAS,
    /** 双向战线推进（含战争迷雾与票数流血）。 */
    RAAS;

    /** 宽容解析模式字符串，默认回退为 {@link #AAS}。 */
    public static ObjectiveModeKey parseOrDefault(String raw, ObjectiveModeKey fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "RAAS" -> RAAS;
            case "AAS" -> AAS;
            default -> fallback;
        };
    }
}
