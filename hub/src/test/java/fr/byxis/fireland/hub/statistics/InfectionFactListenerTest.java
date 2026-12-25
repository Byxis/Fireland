package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.survival.infection.InfectionKind;
import fr.byxis.fireland.survival.infection.PlayerCuredEvent;
import fr.byxis.fireland.survival.infection.PlayerInfectedEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InfectionFactListenerTest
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
    void recordsWhoIsInfectedAndWhoIsHealed()
    {
        List<Fact> facts = new ArrayList<>();
        FactRecorder recorder = new FactRecorder(facts::addAll, 100, Logger.getLogger("test"));
        InfectionFactListener listener = new InfectionFactListener(new PlayerFacts(recorder, Clock.systemUTC(), "6.0"));

        listener.onInfected(new PlayerInfectedEvent(m_player, InfectionKind.BUBONIC));
        listener.onCured(new PlayerCuredEvent(m_player, InfectionKind.BUBONIC));
        recorder.flush();

        assertEquals(List.of("INFECTION_CAUGHT BUBONIC", "INFECTION_CURED BUBONIC"),
                facts.stream().map(fact -> fact.type() + " " + fact.subject()).toList());
    }
}
