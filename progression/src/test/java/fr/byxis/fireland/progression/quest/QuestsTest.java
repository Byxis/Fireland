package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.progression.ProgressionServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class QuestsTest
{
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    @TempDir
    private Path m_folder;

    private ProgressionServer m_server;
    private Quests m_quests;
    private PlayerMock m_player;

    @BeforeEach
    void setUp() throws SQLException
    {
        m_server = new ProgressionServer(m_folder);
        m_quests = m_server.quests();
        m_player = m_server.economy().join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void give(String... _quests)
    {
        m_server.players().update(m_player.getUniqueId(), progress -> progress.withQuests(
                new DailyQuests(TODAY, Stream.of(_quests).map(QuestProgress::start).toList(), false)));
    }

    private void finishEverything()
    {
        give("crafting", "buying", "selling", "wandering-1");
        m_quests.record(m_player, new QuestAction.Craft(5));
        m_quests.record(m_player, new QuestAction.Buy(500));
        m_quests.record(m_player, new QuestAction.Sell(500));
        m_quests.record(m_player, new QuestAction.EnterRegion("station-meteo"));
    }

    private int money()
    {
        return m_server.economy().wallet().balance(m_player).intValue();
    }

    private Optional<Integer> tokens()
    {
        return m_server.economy().tokens().balance(m_player.getUniqueId());
    }

    @Test
    void theFirstConnectionGivesFourQuests()
    {
        m_quests.refresh(m_player);

        assertEquals(4, m_quests.of(m_player).quests().size());
        assertEquals(TODAY, m_quests.of(m_player).date());
    }

    @Test
    void theSameDayKeepsTheQuests()
    {
        m_quests.refresh(m_player);
        DailyQuests quests = m_quests.of(m_player);
        m_server.moveTo("2026-12-14T22:59:59Z");
        m_quests.refresh(m_player);

        assertEquals(quests, m_quests.of(m_player));
        assertEquals(1, m_server.events(QuestsRenewedEvent.class).size());
    }

    @Test
    void midnightInParisGivesNewQuests()
    {
        m_quests.refresh(m_player);
        m_server.moveTo("2026-12-14T23:00:00Z");
        m_quests.refresh(m_player);

        assertEquals(TODAY.plusDays(1), m_quests.of(m_player).date());
        assertFalse(m_server.events(QuestsRenewedEvent.class).getLast().isBonusGiven());
    }

    @Test
    void aFinishedQuestPaysOnce()
    {
        give("crafting", "buying", "selling", "chests");
        m_quests.record(m_player, new QuestAction.Craft(4));
        assertEquals(0, money());
        m_quests.record(m_player, new QuestAction.Craft(1));
        m_quests.record(m_player, new QuestAction.Craft(5));

        assertEquals(100, money());
        assertEquals(30, m_server.levels().progressOf(m_player).experience());
        assertEquals(List.of("crafting"), m_server.events(QuestCompletedEvent.class).stream()
                .map(event -> event.getQuest().id()).toList());
    }

    @Test
    void theBonusIsTakenOnce()
    {
        assertFalse(m_quests.takeBonus(m_player));
        finishEverything();
        int money = money();

        assertTrue(m_quests.takeBonus(m_player));
        assertFalse(m_quests.takeBonus(m_player));
        assertEquals(money + 200, money());
        assertEquals(Optional.of(2), tokens());
    }

    @Test
    void theForgottenBonusIsGivenTheNextDay()
    {
        finishEverything();
        int money = money();
        m_server.moveTo("2026-12-16T10:00:00Z");
        m_quests.refresh(m_player);

        assertEquals(money + 200, money());
        assertTrue(m_server.events(QuestsRenewedEvent.class).getLast().isBonusGiven());
        assertEquals("wandering-2", m_quests.of(m_player).quests().getFirst().quest());
    }

    @Test
    void anActionAfterMidnightCountsForTheNewDay()
    {
        give("crafting", "buying", "selling", "chests");
        m_server.moveTo("2026-12-15T10:00:00Z");
        m_quests.record(m_player, new QuestAction.Craft(5));

        assertEquals(TODAY.plusDays(1), m_quests.of(m_player).date());
    }

    @Test
    void aRemovedQuestIsReplaced()
    {
        give("removed", "buying", "selling", "chests");
        m_quests.refresh(m_player);

        assertEquals(4, m_quests.of(m_player).quests().size());
        assertTrue(m_quests.of(m_player).quests().stream().noneMatch(quest -> "removed".equals(quest.quest())));
    }

    @Test
    void theStaffCanGiveNewQuestsWithoutASecondBonus()
    {
        finishEverything();
        m_quests.takeBonus(m_player);
        DailyQuests finished = m_quests.of(m_player);
        m_quests.reset(m_player);

        assertNotEquals(finished, m_quests.of(m_player));
        assertTrue(m_quests.of(m_player).quests().stream().noneMatch(QuestProgress::isFinished));
        assertTrue(m_quests.of(m_player).isBonusTaken());
    }
}
