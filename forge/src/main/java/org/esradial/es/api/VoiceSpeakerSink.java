package org.esradial.es.api;

import java.util.List;
import java.util.UUID;

/**
 * 客户端战术语音说话人列表汇聚 SPI。
 *
 * <p>由 Espetro 的 {@code TacticalHud} 注册实现，由 EsVoice 实时推送当前活跃说话人，
 * 避免两套 HUD 在战斗中争夺聊天栏区域。</p>
 */
public interface VoiceSpeakerSink {

    /** 单条说话人条目（不可变）。 */
    record SpeakerEntry(UUID playerId, String displayName, int channelId, long expiresAtMillis) { }

    /** 推送最新活跃说话人快照。 */
    void updateSpeakers(List<SpeakerEntry> speakers);

    /** 是否由宿主 HUD 接管说话人绘制（返回 {@code true} 时 EsVoice 自动隐藏独立说话人叠层）。 */
    boolean isTakingOverSpeakerHud();
}
