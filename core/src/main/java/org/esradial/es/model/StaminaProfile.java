package org.esradial.es.model;

/**
 * 地图级体力参数不可变配置快照。
 *
 * <p>由 Espetro 在地图激活时透传给 EsICO，消除两侧体力配置割裂的问题。</p>
 */
public record StaminaProfile(
        boolean enabled,
        int maxStamina,
        int sprintCostPerSecond,
        int jumpCost,
        int regenDelaySeconds,
        int regenPerSecond,
        int fullRecoverySeconds
) {
    /** 禁用体力消耗的快照（如主城大厅）。 */
    public static final StaminaProfile DISABLED = new StaminaProfile(false, 100, 0, 0, 0, 100, 1);

    /** 默认实战体力配置，与 EsICO 默认值保持一致。 */
    public static final StaminaProfile DEFAULT = new StaminaProfile(true, 100, 5, 15, 2, 2, 12);

    public StaminaProfile {
        maxStamina = clampInt(maxStamina, 1, 10_000);
        sprintCostPerSecond = clampInt(sprintCostPerSecond, 0, maxStamina);
        jumpCost = clampInt(jumpCost, 0, maxStamina);
        regenDelaySeconds = clampInt(regenDelaySeconds, 0, 120);
        regenPerSecond = clampInt(regenPerSecond, 0, maxStamina);
        fullRecoverySeconds = clampInt(fullRecoverySeconds, 1, 600);
    }

    /**
     * 计算每秒实际体力恢复量：取基础速率与“保证满恢复时长”所需速率的较大值。
     */
    public int effectiveRegenPerSecond() {
        int floorRate = (int) Math.ceil(maxStamina / (double) fullRecoverySeconds);
        return Math.max(regenPerSecond, Math.max(1, floorRate));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
