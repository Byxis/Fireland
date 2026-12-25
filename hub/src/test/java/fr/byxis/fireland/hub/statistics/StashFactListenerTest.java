package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.world.stash.StashDugEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StashFactListenerTest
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
    void recordsWhoDigsAndWhatTheyFind()
    {
        List<Fact> facts = new ArrayList<>();
        FactRecorder recorder = new FactRecorder(facts::addAll, 100, Logger.getLogger("test"));

        new StashFactListener(new PlayerFacts(recorder, Clock.systemUTC(), "6.0")).onStashDug(new StashDugEvent(m_player, "marble"));
        recorder.flush();

        assertEquals(List.of("STASH_DUG"), facts.stream().map(Fact::type).toList());
        assertEquals(m_player.getUniqueId(), facts.getFirst().player());
        assertEquals("marble", facts.getFirst().subject());
    }
}
