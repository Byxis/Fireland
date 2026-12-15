package fr.byxis.fireland.analytics.fact;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Clock;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class FactTotalsTest
{
    private static final FactPosition NEAR = new FactPosition("world", 1, 64, 1);
    private static final FactPosition FAR = new FactPosition("world", 900, 64, 900);

    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final FactTotals m_kills =
            new FactTotals(new PlayerFacts(m_recorder, Clock.fixed(Facts.NOW, ZoneOffset.UTC), "6.0"));

    private void kill(UUID _player, String _creature, FactPosition _position)
    {
        m_kills.add(PlayerFactType.CREATURE_KILLED, _player, _creature, BigDecimal.ONE, _position);
    }

    private List<String> summarize()
    {
        m_kills.record();
        m_recorder.flush();
        return m_facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).sorted().toList();
    }

    @Test
    void recordsOneFactForManyKills()
    {
        kill(Facts.ANNA, "Infecte", NEAR);
        kill(Facts.ANNA, "Infecte", FAR);

        assertEquals(List.of("CREATURE_KILLED Infecte 2"), summarize());
        assertEquals(Facts.ANNA, m_facts.getFirst().player());
        assertEquals(FAR, m_facts.getFirst().position());
    }

    @Test
    void separatesThePlayersAndTheCreatures()
    {
        kill(Facts.ANNA, "Infecte", NEAR);
        kill(Facts.ANNA, "Hurleur", NEAR);
        kill(Facts.BORIS, "Infecte", NEAR);

        assertEquals(List.of("CREATURE_KILLED Hurleur 1", "CREATURE_KILLED Infecte 1", "CREATURE_KILLED Infecte 1"),
                summarize());
    }

    @Test
    void addsTheAmounts()
    {
        m_kills.add(PlayerFactType.WEAPON_DAMAGE, Facts.ANNA, "ak47", new BigDecimal("4.5"), NEAR);
        m_kills.add(PlayerFactType.WEAPON_DAMAGE, Facts.ANNA, "ak47", new BigDecimal("6"), NEAR);
        m_kills.add(PlayerFactType.WEAPON_HIT, Facts.ANNA, "ak47", BigDecimal.ONE, NEAR);

        assertEquals(List.of("WEAPON_DAMAGE ak47 10.5", "WEAPON_HIT ak47 1"), summarize());
    }

    @Test
    void neverRecordsTheSameKillTwice()
    {
        kill(Facts.ANNA, "Infecte", NEAR);
        summarize();

        assertEquals(List.of("CREATURE_KILLED Infecte 1"), summarize());
    }
}
