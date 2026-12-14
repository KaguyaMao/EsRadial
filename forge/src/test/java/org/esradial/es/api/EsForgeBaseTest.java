package org.esradial.es.api;

import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import org.esradial.es.client.state.ClientBattlefieldView;
import org.esradial.es.model.MatchPhaseKey;
import org.esradial.es.model.TeamSide;
import org.esradial.es.network.EsBufCodec;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * EsRadial Forge 底座模块单元测试：覆盖 SPI 定位、强边界编解码与客户端共享状态视图。
 */
final class EsForgeBaseTest {

    @AfterEach
    void tearDown() {
        EsServices.clearAll();
        ClientBattlefieldView.reset();
    }

    @Test
    void serviceRegistryRegistersResolvesAndUnregistersSafely() {
        VoiceSpeakerSink sink = new VoiceSpeakerSink() {
            @Override
            public void updateSpeakers(List<SpeakerEntry> speakers) { }

            @Override
            public boolean isTakingOverSpeakerHud() { return true; }
        };

        assertTrue(EsServices.find(VoiceSpeakerSink.class).isEmpty());
        EsServices.register(VoiceSpeakerSink.class, sink);
        assertSame(sink, EsServices.require(VoiceSpeakerSink.class));

        // 传入不同实例不应误注销
        EsServices.unregister(VoiceSpeakerSink.class, new VoiceSpeakerSink() {
            @Override public void updateSpeakers(List<SpeakerEntry> speakers) { }
            @Override public boolean isTakingOverSpeakerHud() { return false; }
        });
        assertTrue(EsServices.find(VoiceSpeakerSink.class).isPresent());

        EsServices.unregister(VoiceSpeakerSink.class, sink);
        assertTrue(EsServices.find(VoiceSpeakerSink.class).isEmpty());
    }

    @Test
    void esBufCodecEnforcesBoundsAndRoundTripsValidData() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        EsBufCodec.writeBoundedUtf(buf, "hello_es", 32);
        EsBufCodec.writeEnum(buf, TeamSide.ATTACK);
        EsBufCodec.writeBoundedList(buf, List.of("A", "B"), 8, (b, s) -> EsBufCodec.writeBoundedUtf(b, s, 16));
        buf.writeDouble(123.5);

        assertEquals("hello_es", EsBufCodec.readBoundedUtf(buf, 32));
        assertEquals(TeamSide.ATTACK, EsBufCodec.readEnum(buf, TeamSide.class, "team"));
        assertEquals(List.of("A", "B"), EsBufCodec.readBoundedList(buf, 8, "list", b -> EsBufCodec.readBoundedUtf(b, 16)));
        assertEquals(123.5, EsBufCodec.readFiniteCoord(buf, "x"));

        // 恶意负长度与超大集合必须被拒绝
        FriendlyByteBuf malicious = new FriendlyByteBuf(Unpooled.buffer());
        malicious.writeVarInt(-5);
        assertThrows(IllegalArgumentException.class,
                () -> EsBufCodec.readBoundedList(malicious, 64, "bad", FriendlyByteBuf::readInt));

        FriendlyByteBuf nanBuf = new FriendlyByteBuf(Unpooled.buffer());
        nanBuf.writeDouble(Double.NaN);
        assertThrows(IllegalArgumentException.class, () -> EsBufCodec.readFiniteCoord(nanBuf, "nanX"));
    }

    @Test
    void clientBattlefieldViewTracksSnapshotAndResetsCleanly() {
        UUID vehId = UUID.randomUUID();
        var vehicle = new TacticalSnapshot.FriendlyVehiclePoint(
                vehId, TeamSide.ATTACK, "sbw:ztz_99a", "99A", null, 10, 64, 20, 0f, 1, 2, true);
        ClientBattlefieldView.setPhase(MatchPhaseKey.BATTLE);
        ClientBattlefieldView.setLocalTeam(TeamSide.ATTACK);
        ClientBattlefieldView.setTickets(280, 1200);
        ClientBattlefieldView.setSnapshot(new TacticalSnapshot(1L, 2L, List.of(), List.of(), List.of(), List.of(), List.of(vehicle)));

        assertEquals(MatchPhaseKey.BATTLE, ClientBattlefieldView.phase());
        assertEquals(TeamSide.ATTACK, ClientBattlefieldView.localTeam());
        assertTrue(ClientBattlefieldView.isFriendlyVehicle(vehId));

        ClientBattlefieldView.reset();
        assertEquals(MatchPhaseKey.LOBBY, ClientBattlefieldView.phase());
        assertNull(ClientBattlefieldView.localTeam());
        assertFalse(ClientBattlefieldView.isFriendlyVehicle(vehId));
        assertEquals(0, ClientBattlefieldView.attackTickets());
    }
}
