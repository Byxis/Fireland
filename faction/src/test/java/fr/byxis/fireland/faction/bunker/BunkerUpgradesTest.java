package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.bunker.event.BunkerUpgradedEvent;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class BunkerUpgradesTest
{
    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private PlayerMock m_leader;
    private PlayerMock m_member;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.settle(m_leader, "Loups", m_member);
        EconomyServer.read(m_leader);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private void upgrade()
    {
        m_server.services().actions().upgrade(m_leader);
        if (m_server.factions().isAsking())
        {
            m_server.factions().accept();
        }
    }

    private Optional<MessageKey> refusal(PlayerMock _player)
    {
        return m_server.services().upgrades().refuse(_player);
    }

    private static Optional<MessageKey> refused(MessageKey _reason)
    {
        return Optional.of(_reason);
    }

    @Test
    void theLevelCountsWithTheMoneyAndTheBlocksFollow()
    {
        m_server.services().visits().enter(m_member);
        upgrade();

        assertEquals(2, m_server.bunkerOf(m_leader).level());
        assertEquals(23000, m_server.factions().factionOf(m_leader).money());
        assertEquals(1, m_server.factions().events(BunkerUpgradedEvent.class).size());
        assertEquals(List.of("default1@1"), m_server.built());
        assertTrue(m_server.isInBunkerWorld(m_member));
        assertEquals(refused(BunkerRefusal.UNDER_WORKS), refusal(m_leader));

        m_server.finishWorks();
        assertEquals("default2@1", m_server.built().getLast());
        assertFalse(m_server.isInBunkerWorld(m_member));
        assertFalse(m_server.isInBunkerWorld(m_leader));
        assertEquals(Optional.empty(), m_server.services().visits().enter(m_member));
    }

    @Test
    void nobodyEntersDuringTheWarning()
    {
        upgrade();

        assertEquals(refused(BunkerRefusal.UNDER_WORKS), m_server.services().visits().enter(m_member));
    }

    @Test
    void theReasonOfARefusalIsGiven()
    {
        assertEquals(refused(Refusal.NOT_ALLOWED), refusal(m_member));
        assertEquals(refused(Refusal.NO_FACTION), refusal(m_server.join("Carl")));
        m_server.factions().set(m_leader, 8, 14999);
        assertEquals(refused(Refusal.TREASURY_EMPTY), refusal(m_leader));
        m_server.setLevel(m_leader, 3);
        m_server.factions().set(m_leader, 5, 15000);
        assertEquals(refused(BunkerRefusal.FACTION_LEVEL_TOO_LOW), refusal(m_leader));
        m_server.setLevel(m_leader, 13);
        assertEquals(refused(BunkerRefusal.LAST_LEVEL), refusal(m_leader));
        PlayerMock other = m_server.join("Dora");
        m_server.factions().found(other, "Renards");
        assertEquals(refused(BunkerRefusal.NO_BUNKER), refusal(other));
    }

    @Test
    void theLeaderPaysTheTokens()
    {
        m_server.setLevel(m_leader, 7);
        m_server.giveTokens(m_leader, 300);
        upgrade();

        assertEquals(8, m_server.bunkerOf(m_leader).level());
        assertEquals(50, m_server.tokensOf(m_leader));
        assertEquals(0, m_server.factions().factionOf(m_leader).money());
    }

    @Test
    void withoutTokensNothingIsTaken()
    {
        m_server.setLevel(m_leader, 7);
        m_server.giveTokens(m_leader, 249);
        upgrade();

        assertEquals(7, m_server.bunkerOf(m_leader).level());
        assertEquals(249, m_server.tokensOf(m_leader));
        assertEquals(38000, m_server.factions().factionOf(m_leader).money());
        assertEquals(Optional.empty(), refusal(m_leader));
    }

    @Test
    void aFactionThatChangedBeforeTheAnswerGetsTheTokensBack()
    {
        m_server.setLevel(m_leader, 7);
        m_server.giveTokens(m_leader, 300);
        m_server.services().actions().upgrade(m_leader);
        m_server.factions().set(m_leader, 8, 100);
        m_server.factions().accept();

        assertEquals(300, m_server.tokensOf(m_leader));
        assertEquals(7, m_server.bunkerOf(m_leader).level());
        assertEquals("faction.refused.treasury-empty", EconomyServer.read(m_leader).getLast());
    }

    @Test
    void theEndOfTheFactionStopsTheWorks()
    {
        upgrade();
        m_server.factions().memberships().disband(m_leader);
        m_server.replay();
        m_server.finishWorks();

        assertEquals("erased@1", m_server.built().getLast());
    }

    @Test
    void aCrashUndoesTheWholeUpgrade()
    {
        m_server.setLevel(m_leader, 7);
        m_server.giveTokens(m_leader, 300);
        m_server.services().saver().saveAll();
        upgrade();
        assertEquals(50, m_server.tokensOf(m_leader));

        m_server.restart();
        m_server.economy().tokens().cancelPending();
        m_server.economy().tokens().connect(m_leader.getUniqueId());

        assertEquals(7, m_server.bunkerOf(m_leader).level());
        assertEquals(300, m_server.tokensOf(m_leader));
    }

    @Test
    void anUpgradeKeepsWhatTheMachinesMade()
    {
        m_server.setLevel(m_leader, 2);
        m_server.wait(Duration.ofHours(12));
        upgrade();
        Product steak = m_server.rules().productsOf(Machine.KITCHEN).getFirst();

        assertEquals(16, m_server.services().machines().count(m_server.bunkerOf(m_leader), steak));
        m_server.wait(Duration.ofHours(12));
        assertEquals(48, m_server.services().machines().count(m_server.bunkerOf(m_leader), steak));
    }
}
