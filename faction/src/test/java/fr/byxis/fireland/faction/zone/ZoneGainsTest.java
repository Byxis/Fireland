package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.economy.EconomyServer;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneGainsTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void nothingIsPaidBeforeMidnight()
    {
        m_server.own(m_wolf);
        pay(Duration.ofHours(5));
        assertEquals(100, money());
    }

    @Test
    void eachMidnightPaysTheDayOnce()
    {
        m_server.own(m_wolf);
        pay(Duration.ofHours(6));
        pay(Duration.ofHours(1));
        assertEquals(600, money());
    }

    @Test
    void theMissedDaysArePaidLater()
    {
        m_server.own(m_wolf);
        pay(Duration.ofDays(3));
        assertEquals(1600, money());
    }

    @Test
    void theEndPaysTheLastGainAndFreesTheZone()
    {
        m_server.factions().set(m_wolf, 5, 0);
        m_server.own(m_wolf);
        pay(Duration.ofDays(20));
        assertEquals(7 * 500 + 2000, money());
        assertEquals(20, tokensOf(m_wolf));
        assertEquals(Optional.empty(), m_server.zones().ownerOf(ZoneServer.HARBOR));
        assertEquals(Duration.ofDays(7), m_server.zones().heldFor(ZoneServer.HARBOR,
                m_server.factions().factionOf(m_wolf).id(), m_server.now()));
    }

    @Test
    void aParticipantWhoLeftTheFactionReceivesNothing()
    {
        PlayerMock deserter = m_server.join("Carl");
        PlayerMock absent = m_server.join("Dora");
        PlayerMock bear = m_server.lead("Ben", "Ours", deserter, absent);
        m_server.zones().capture(m_server.harbor(), m_server.factions().factionOf(bear),
                Set.of(bear.getUniqueId(), deserter.getUniqueId()), m_server.now());
        m_server.factions().memberships().leave(deserter);
        pay(Duration.ofDays(7));
        assertEquals(List.of(20, 0, 0), List.of(tokensOf(bear), tokensOf(deserter), tokensOf(absent)));
    }

    @Test
    void whatDoesNotFitIsLostAndTheMembersKnowIt()
    {
        int maximum = m_server.factions().rules().levelOf(m_server.factions().factionOf(m_wolf)).money();
        m_server.factions().set(m_wolf, 1, maximum - 100);
        m_server.own(m_wolf);
        EconomyServer.read(m_wolf);
        pay(Duration.ofDays(1));
        assertEquals(maximum, money());
        assertEquals(List.of("zone.gain.received", "zone.gain.lost"), EconomyServer.read(m_wolf));
    }

    private void pay(Duration _later)
    {
        m_server.factions().wait(_later);
        m_server.gains().pay(m_server.harbor(), m_server.now());
    }

    private int money()
    {
        return m_server.factions().factionOf(m_wolf).money();
    }

    private int tokensOf(PlayerMock _player)
    {
        return m_server.economy().tokens().balance(_player.getUniqueId()).orElseThrow();
    }
}
