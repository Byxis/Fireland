package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.Faction;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class FirstVisitTest
{
    @TempDir
    private Path m_folder;

    private BunkerServer m_server;
    private PlayerMock m_leader;
    private PlayerMock m_member;
    private Faction m_faction;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new BunkerServer(m_folder);
        m_leader = m_server.join("Anna");
        m_member = m_server.join("Ben");
        m_server.slowBuilds();
        m_server.settle(m_leader, "Loups", m_member);
        m_faction = m_server.factions().factionOf(m_leader);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    private void enter(PlayerMock _player)
    {
        m_server.services().actions().enter(_player);
    }

    @Test
    void thePlayerEntersWhenTheBunkerIsReady()
    {
        assertFalse(m_server.isInBunkerWorld(m_leader));
        assertEquals(List.of("bunker.works.building"), EconomyServer.read(m_leader));
        EconomyServer.read(m_member);
        enter(m_member);
        enter(m_member);
        assertEquals(List.of("bunker.works.building", "bunker.works.building"), EconomyServer.read(m_member));

        m_server.finishBuilds();

        assertTrue(m_server.isInBunkerWorld(m_leader));
        assertTrue(m_server.isInBunkerWorld(m_member));
        assertEquals(List.of("bunker.entered"), EconomyServer.read(m_member));
        assertEquals(1, m_server.built().size());
    }

    @Test
    void aMemberWaitsForTheEndOfTheWorks()
    {
        m_server.finishBuilds();
        m_server.services().upgrades().upgrade(m_leader, refusal -> fail(refusal.path()));
        EconomyServer.read(m_member);

        enter(m_member);
        assertEquals(List.of("bunker.works.building"), EconomyServer.read(m_member));
        m_server.finishWorks();
        assertFalse(m_server.isInBunkerWorld(m_member));
        m_server.finishBuilds();

        assertTrue(m_server.isInBunkerWorld(m_member));
        assertFalse(m_server.isInBunkerWorld(m_leader));
    }

    @Test
    void theRulesOfTheEntryAreCheckedAgain()
    {
        EconomyServer.read(m_leader);
        m_server.fight(m_leader);

        m_server.finishBuilds();

        assertFalse(m_server.isInBunkerWorld(m_leader));
        assertEquals(List.of("bunker.refused.in-combat"), EconomyServer.read(m_leader));
    }

    @Test
    void aPlayerWhoLeftStaysOutside()
    {
        m_leader.disconnect();

        m_server.finishBuilds();

        assertTrue(m_server.services().visits().inside(m_faction.id()).isEmpty());
        enter(m_member);
        assertTrue(m_server.isInBunkerWorld(m_member));
    }

    @Test
    void aFailedBuildIsToldAndTriedAgain()
    {
        EconomyServer.read(m_leader);
        m_server.breakSchematics();
        m_server.finishBuilds();
        assertEquals(List.of("bunker.refused.not-built"), EconomyServer.read(m_leader));

        enter(m_leader);
        assertEquals(List.of("bunker.works.building"), EconomyServer.read(m_leader));
    }

    @Test
    void aBunkerErasedDuringItsBuildStaysClosed()
    {
        m_server.services().sites().erase(m_server.bunkerOf(m_leader));

        m_server.finishBuilds();

        assertFalse(m_server.isInBunkerWorld(m_leader));
        assertTrue(m_server.services().sites().entranceOf(m_server.bunkerOf(m_leader)).isEmpty());
    }
}
