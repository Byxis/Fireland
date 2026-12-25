package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactPosition;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Entrance;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.NestName;
import fr.byxis.fireland.nest.definition.NestReward;
import fr.byxis.fireland.nest.definition.Opening;
import fr.byxis.fireland.nest.definition.Signals;
import fr.byxis.fireland.nest.expedition.ExpeditionLostEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionStartedEvent;
import fr.byxis.fireland.nest.expedition.ExpeditionWonEvent;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.junit.jupiter.api.Test;

class NestFactListenerTest
{
    private static final BlockPosition BLOCK = Position.block(0, 0, 0);
    private static final Nest CRYPT = new Nest("crypte", new NestName("Crypte", "Crypt"), Material.STONE, 6, true,
            new Opening(Set.of(), null), List.of(), new NestReward(18, 500, null, null), null, Position.fine(0, 0, 0),
            new Entrance("world", Position.fine(311.5, 65, -207.5)), new Signals(BLOCK, BLOCK, null, List.of()), Map.of());

    private final List<Fact> m_facts = new ArrayList<>();
    private final FactRecorder m_recorder = new FactRecorder(m_facts::addAll, 100, Logger.getLogger("test"));
    private final NestFactListener m_listener =
            new NestFactListener(new PlayerFacts(m_recorder, Clock.systemUTC(), "6.0"));

    @Test
    void recordsEachStepForThePlayersOfTheStart()
    {
        UUID anna = UUID.randomUUID();

        m_listener.onStart(new ExpeditionStartedEvent(CRYPT, Difficulty.ESCAPE, Set.of(anna)));
        m_listener.onSuccess(new ExpeditionWonEvent(CRYPT, Difficulty.ESCAPE, Set.of(anna), Duration.ofMinutes(20),
                Map.of()));
        m_listener.onFailure(new ExpeditionLostEvent(CRYPT, Difficulty.BLOOD_MOON, Set.of(anna, UUID.randomUUID()),
                Duration.ofSeconds(90)));
        m_recorder.flush();

        assertEquals(List.of("NEST_STARTED crypte ESCAPE null", "NEST_WON crypte ESCAPE 1200",
                "NEST_LOST crypte BLOOD_MOON 90", "NEST_LOST crypte BLOOD_MOON 90"),
                m_facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).toList());
        assertEquals(anna, m_facts.getFirst().player());
        assertEquals(new FactPosition("world", 311, 65, -208), m_facts.getFirst().position());
    }
}
