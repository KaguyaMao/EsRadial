package org.esradial.es.model;

import java.util.Locale;

/**
 * ES 系列统一的作战阵营标识，用于替代散落各处的魔法字符串。
 */
public enum TeamSide {
    /** 进攻方阵营。 */
    ATTACK("ATTACK", "espetro_attack", 0xFFD9534F),
    /** 防守方阵营。 */
    DEFEND("DEFEND", "espetro_defend", 0xFF4A90E2);

    private final String id;
    private final String scoreboardTeamName;
    private final int defaultArgb;

    TeamSide(String id, String scoreboardTeamName, int defaultArgb) {
        this.id = id;
        this.scoreboardTeamName = scoreboardTeamName;
        this.defaultArgb = defaultArgb;
    }

    /** 返回跨模组协议使用的标准大写标识。 */
    public String id() {
        return id;
    }

    /** 返回对应原版计分板队伍名称。 */
    public String scoreboardTeamName() {
        return scoreboardTeamName;
    }

    /** 返回默认阵营主题 ARGB 颜色。 */
    public int defaultArgb() {
        return defaultArgb;
    }

    /** 返回敌对阵营。 */
    public TeamSide opposite() {
        return this == ATTACK ? DEFEND : ATTACK;
    }

    /**
     * 宽容解析阵营标识，兼容大小写与原版计分板队名；无法识别时返回 {@code null}。
     */
    public static TeamSide parseNullable(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ATTACK", "ESPETRO_ATTACK", "ATK", "RED" -> ATTACK;
            case "DEFEND", "ESPETRO_DEFEND", "DEF", "BLUE" -> DEFEND;
            default -> null;
        };
    }

    /**
     * 严格解析阵营标识，非法值抛出 {@link IllegalArgumentException}。
     */
    public static TeamSide require(String raw) {
        TeamSide side = parseNullable(raw);
        if (side == null) {
            throw new IllegalArgumentException("无效的阵营标识: " + raw);
        }
        return side;
    }
}
