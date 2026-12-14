package org.esradial.es.api;

import org.esradial.es.model.TeamSide;

/**
 * 战场战术快照查询服务 SPI，由 Espetro 注册实现。
 */
public interface BattlefieldSnapshotService {
    /** 返回面向指定阵营过滤后的不可变战术快照。 */
    TacticalSnapshot snapshotForTeam(TeamSide team);

    /** 返回当前全局快照版本号，用于 O(1) 脏检查。 */
    long currentRevision();
}
