package org.esradial.es.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 核心领域模型（阵营、阶段、体力、边界与蓝图空间变换）单元测试。
 */
final class EsCoreModelsTest {

    @Test
    void teamSideParsesCanonicalAndLegacyAliases() {
        assertEquals(TeamSide.ATTACK, TeamSide.parseNullable("attack"));
        assertEquals(TeamSide.ATTACK, TeamSide.parseNullable("espetro_attack"));
        assertEquals(TeamSide.DEFEND, TeamSide.parseNullable("DEFEND"));
        assertEquals(TeamSide.DEFEND, TeamSide.parseNullable("espetro_defend"));
        assertNull(TeamSide.parseNullable("spectator"));
        assertEquals(TeamSide.DEFEND, TeamSide.ATTACK.opposite());
        assertThrows(IllegalArgumentException.class, () -> TeamSide.require("unknown"));
    }

    @Test
    void matchPhaseKeyMapsLegacyPhasesAndSemantics() {
        assertEquals(MatchPhaseKey.LOBBY, MatchPhaseKey.parseOrDefault("WAITING_FOR_PLAYERS", MatchPhaseKey.BATTLE));
        assertEquals(MatchPhaseKey.COMMANDER_VOTE, MatchPhaseKey.parseOrDefault("ATTACK_COMMANDER_VOTE", MatchPhaseKey.LOBBY));
        assertTrue(MatchPhaseKey.LOBBY.isLobbyLike());
        assertTrue(MatchPhaseKey.BATTLE.isCombatOrDeploying());
        assertFalse(MatchPhaseKey.MAP_VOTE.isCombatOrDeploying());
    }

    @Test
    void staminaProfileClampsInvalidInputsAndGuaranteesRecoveryFloor() {
        StaminaProfile p = new StaminaProfile(true, 100, 999, -5, -1, 1, 10);
        assertEquals(100, p.sprintCostPerSecond());
        assertEquals(0, p.jumpCost());
        assertEquals(0, p.regenDelaySeconds());
        assertEquals(10, p.effectiveRegenPerSecond());
    }

    @Test
    void bounds2DNormalizesCornersAndComputesCircumcircle() {
        Bounds2D b = new Bounds2D(100, 200, 0, 100);
        assertEquals(0.0, b.minX());
        assertEquals(100.0, b.maxX());
        assertEquals(50.0, b.centerX());
        assertEquals(150.0, b.centerZ());
        assertTrue(b.containsRect(50, 150));
        assertFalse(b.containsRect(105, 150));
        // 矩形外侧但在外接圆内
        assertTrue(b.containsCircumcircle(110, 150));
        assertFalse(b.containsCircumcircle(200, 150));
    }

    @Test
    void fortificationTransformMatchesMinecraftMirrorThenRotateOrder() {
        // 锚点 (10, 64, 20)，局部 (2, 1, 3)
        var none = new FortificationTransformSpec(10, 64, 20, 0, FortificationTransformSpec.MirrorAxis.NONE);
        assertEquals(new FortificationTransformSpec.IntVec3(12, 65, 23), none.transformLocal(2, 1, 3));

        // 顺时针 90°: (x, z) -> (-z, x) => (-3, 2)
        var cw90 = none.rotateClockwise();
        assertEquals(new FortificationTransformSpec.IntVec3(7, 65, 22), cw90.transformLocal(2, 1, 3));

        // 180°: (-2, -3)
        var cw180 = cw90.rotateClockwise();
        assertEquals(new FortificationTransformSpec.IntVec3(8, 65, 17), cw180.transformLocal(2, 1, 3));

        // 逆时针 90°: (z, -x) => (3, -2)
        var ccw90 = cw180.rotateClockwise();
        assertEquals(new FortificationTransformSpec.IntVec3(13, 65, 18), ccw90.transformLocal(2, 1, 3));

        // 先 LEFT_RIGHT (翻转 Z -> (2, -3))，再顺时针 90° -> (3, 2)
        var mirrorAndRotate = new FortificationTransformSpec(
                10, 64, 20, 1, FortificationTransformSpec.MirrorAxis.LEFT_RIGHT);
        assertEquals(new FortificationTransformSpec.IntVec3(13, 65, 22), mirrorAndRotate.transformLocal(2, 1, 3));
    }
}
