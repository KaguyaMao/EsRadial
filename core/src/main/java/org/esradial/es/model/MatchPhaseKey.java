package org.esradial.es.model;

import java.util.Locale;

/**
 * 跨模组共享的对局生命周期阶段键。
 *
 * <p>各伴生模组（如 EsPoints、EsVoice、EsICO、EsWeather）通过本枚举感知对局状态，
 * 避免直接依赖 Espetro 内部实现类或硬编码维度判断。</p>
 */
public enum MatchPhaseKey {
    LOBBY,
    MAP_VOTE,
    MAP_REVEAL,
    MAP_LOADING,
    TEAM_SELECT,
    TEAM_ASSIGN_SHOW,
    COMMANDER_VOTE,
    FACTION_LOCK_REVEAL,
    ATTACK_FACTION_SELECT,
    DEFEND_FACTION_SELECT,
    FACTION_REVEAL,
    DEPLOYING,
    BATTLE,
    ROUND_END,
    CLEANUP;

    /** 是否处于主城大厅或清理态（非活跃对局）。 */
    public boolean isLobbyLike() {
        return this == LOBBY || this == CLEANUP;
    }

    /** 是否处于开战前准备流程（投票、切图、选边、选编制）。 */
    public boolean isPreBattleFlow() {
        return switch (this) {
            case MAP_VOTE, MAP_REVEAL, MAP_LOADING, TEAM_SELECT, TEAM_ASSIGN_SHOW,
                    COMMANDER_VOTE, FACTION_LOCK_REVEAL, ATTACK_FACTION_SELECT,
                    DEFEND_FACTION_SELECT, FACTION_REVEAL -> true;
            default -> false;
        };
    }

    /** 是否已进入可部署或实战对抗阶段（此时允许体力消耗、标点、工事与据点互动）。 */
    public boolean isCombatOrDeploying() {
        return this == DEPLOYING || this == BATTLE;
    }

    /** 战场维度是否已就绪且允许玩家活动或结算展示。 */
    public boolean isBattlefieldActive() {
        return this == TEAM_SELECT || this == TEAM_ASSIGN_SHOW || this == COMMANDER_VOTE
                || this == FACTION_LOCK_REVEAL || this == ATTACK_FACTION_SELECT
                || this == DEFEND_FACTION_SELECT || this == FACTION_REVEAL
                || this == DEPLOYING || this == BATTLE || this == ROUND_END;
    }

    /** 宽容解析阶段名称（兼容已废弃的旧阶段名）。 */
    public static MatchPhaseKey parseOrDefault(String raw, MatchPhaseKey fallback) {
        if (raw == null || raw.isBlank()) {
            return fallback;
        }
        String upper = raw.trim().toUpperCase(Locale.ROOT);
        if ("WAITING_FOR_PLAYERS".equals(upper)) {
            return LOBBY;
        }
        if ("DEFEND_COMMANDER_VOTE".equals(upper) || "ATTACK_COMMANDER_VOTE".equals(upper)) {
            return COMMANDER_VOTE;
        }
        try {
            return valueOf(upper);
        } catch (IllegalArgumentException ignored) {
            return fallback;
        }
    }
}
