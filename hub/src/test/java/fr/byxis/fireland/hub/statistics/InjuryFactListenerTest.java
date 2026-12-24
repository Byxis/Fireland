package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.survival.injury.LegBrokenEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InjuryFactListenerTest
{
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer("Player");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void recordsWhoBreaksALeg()
    {
        List<Fact> facts = new ArrayList<>();
        FactRecorder recorder = new FactRecorder(facts::addAll, 100, Logger.getLogger("test"));

        new InjuryFactListener(new PlayerFacts(recorder, Clock.systemUTC(), "6.0")).onLegBroken(new LegBrokenEvent(m_player));
        recorder.flush();

        assertEquals(List.of("LEG_BROKEN"), facts.stream().map(Fact::type).toList());
        assertEquals(m_player.getUniqueId(), facts.getFirst().player());
    }
}
