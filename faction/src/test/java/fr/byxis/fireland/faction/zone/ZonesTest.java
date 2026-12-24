package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZonesTest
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
    void aSaveKeepsTheOwnerAndTheParticipants()
    {
        m_server.own(m_wolf);
        m_server.zones().save();
        Zones restarted = m_server.reload(m_server.factions().factions());
        assertEquals(m_server.zones().ownerOf(ZoneServer.HARBOR), restarted.ownerOf(ZoneServer.HARBOR));
        assertEquals(Set.of(m_wolf.getUniqueId()), restarted.ownerOf(ZoneServer.HARBOR).orElseThrow().participants());
    }

    @Test
    void aCrashBringsTheLastSaveBack()
    {
        m_server.zones().save();
        m_server.own(m_wolf);
        assertEquals(Optional.empty(), m_server.reload(m_server.factions().factions()).ownerOf(ZoneServer.HARBOR));
    }

    @Test
    void theTimesOfAFactionAddUp()
    {
        int wolves = m_server.factions().factionOf(m_wolf).id();
        m_server.own(m_wolf);
        m_server.factions().wait(Duration.ofHours(2));
        m_server.zones().free(ZoneServer.HARBOR, m_server.now());
        m_server.factions().wait(Duration.ofHours(5));
        m_server.own(m_wolf);
        m_server.factions().wait(Duration.ofHours(1));
        m_server.zones().save();

        Zones restarted = m_server.reload(m_server.factions().factions());
        assertEquals(Duration.ofHours(3), restarted.heldFor(ZoneServer.HARBOR, wolves, m_server.now()));
    }

    @Test
    void anotherFactionTakesTheZone()
    {
        PlayerMock bear = m_server.lead("Ben", "Ours");
        m_server.own(m_wolf);
        m_server.factions().wait(Duration.ofHours(2));
        m_server.own(bear);
        assertEquals(m_server.factions().factionOf(bear).id(),
                m_server.zones().ownerOf(ZoneServer.HARBOR).orElseThrow().faction());
        assertEquals(Duration.ofHours(2), m_server.zones().heldFor(ZoneServer.HARBOR,
                m_server.factions().factionOf(m_wolf).id(), m_server.now()));
        assertEquals(2, m_server.factions().events(ZoneCapturedEvent.class).size());
    }

    @Test
    void aFactionThatNoLongerExistsHasNoZone()
    {
        m_server.own(m_wolf);
        m_server.zones().save();
        m_server.factions().memberships().disband(m_server.factions().factionOf(m_wolf));
        assertEquals(Optional.empty(), m_server.reload(m_server.factions().factions()).ownerOf(ZoneServer.HARBOR));
    }
}
