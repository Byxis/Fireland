package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class CreatureKillsTest
{
    private static final FactPosition NEAR = new FactPosition("world", 1, 64, 1);
    private static final FactPosition FAR = new FactPosition("world", 900, 64, 900);

    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final CreatureKills m_kills =
            new CreatureKills(new PlayerFacts(m_recorder, Clock.fixed(Facts.NOW, ZoneOffset.UTC), "6.0"));

    private List<String> summarize()
    {
        m_kills.record();
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).sorted().toList();
    }

    @Test
    void recordsOneFactForManyKills()
    {
        m_kills.add(Facts.ANNA, "Infecte", NEAR);
        m_kills.add(Facts.ANNA, "Infecte", FAR);

        assertEquals(List.of("CREATURE_KILLED Infecte 2"), summarize());
        assertEquals(Facts.ANNA, m_facts.getFirst().player());
        assertEquals(FAR, m_facts.getFirst().position());
    }

    @Test
    void separatesThePlayersAndTheCreatures()
    {
        m_kills.add(Facts.ANNA, "Infecte", NEAR);
        m_kills.add(Facts.ANNA, "Hurleur", NEAR);
        m_kills.add(Facts.BORIS, "Infecte", NEAR);

        assertEquals(List.of("CREATURE_KILLED Hurleur 1", "CREATURE_KILLED Infecte 1", "CREATURE_KILLED Infecte 1"),
                summarize());
    }

    @Test
    void neverRecordsTheSameKillTwice()
    {
        m_kills.add(Facts.ANNA, "Infecte", NEAR);
        summarize();

        assertEquals(List.of("CREATURE_KILLED Infecte 1"), summarize());
    }
}
