package fr.byxis.fireland.hub.statistics;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.analytics.fact.Fact;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.progression.level.LevelReachedEvent;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.NationChangedEvent;
import fr.byxis.fireland.progression.nation.RankReachedEvent;
import fr.byxis.fireland.progression.quest.Quest;
import fr.byxis.fireland.progression.quest.QuestCompletedEvent;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ProgressionFactListenerTest
{
    private final ServerMock m_server = MockBukkit.mock();

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void recordsEachStepOfAPlayer()
    {
        PlayerMock player = m_server.addPlayer();
        List<Fact> facts = new ArrayList<>();
        FactRecorder recorder = new FactRecorder(facts::addAll, 100, Logger.getLogger("test"));
        m_server.getPluginManager().registerEvents(
                new ProgressionFactListener(new PlayerFacts(recorder, Clock.systemUTC(), "6.0")),
                MockBukkit.createMockPlugin());

        m_server.getPluginManager().callEvent(new LevelReachedEvent(player, 3, 5));
        m_server.getPluginManager().callEvent(new NationChangedEvent(player, Nation.NEUTRAL, Nation.STATE));
        m_server.getPluginManager().callEvent(new RankReachedEvent(player, Nation.STATE, 1));
        m_server.getPluginManager().callEvent(new QuestCompletedEvent(player, new Quest("chests", null, 10, 0, null)));
        recorder.flush();

        assertEquals(List.of("LEVEL_REACHED null 5", "NATION_CHOSEN STATE null", "RANK_REACHED STATE 1",
                "QUEST_COMPLETED chests null"),
                facts.stream().map(fact -> fact.type() + " " + fact.subject() + " " + fact.amount()).toList());
    }
}
