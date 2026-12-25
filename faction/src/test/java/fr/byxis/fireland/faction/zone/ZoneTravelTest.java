package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.economy.EconomyServer;
import fr.byxis.fireland.faction.Perk;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ZoneTravelTest
{
    @TempDir
    private Path m_folder;

    private ZoneServer m_server;
    private PlayerMock m_wolf;
    private boolean m_isFree = true;
    private ZoneTravel m_travel;

    @BeforeEach
    void start() throws SQLException
    {
        m_server = new ZoneServer(m_folder);
        m_wolf = m_server.lead("Anna", "Loups");
        m_server.own(m_wolf);
        m_server.factions().set(m_wolf, 1, 0, Perk.ZONE_TELEPORT);
        m_server.file().put(m_server.harbor().withArrival(BlockPlace.of(m_server.center())));
        m_travel = create(m_server.zones());
        m_wolf.setGameMode(GameMode.CREATIVE);
        EconomyServer.read(m_wolf);
    }

    @AfterEach
    void stop()
    {
        m_server.close();
    }

    @Test
    void thePlayerPaysOnArrival()
    {
        travel();
        assertEquals(m_server.harbor().arrival().flatMap(BlockPlace::location).orElseThrow(), m_wolf.getLocation());
        assertEquals(new BigDecimal("998500"), money());
    }

    @Test
    void theTeleportWorksOnceAnHour()
    {
        travel();
        m_server.factions().wait(Duration.ofMinutes(59));
        assertEquals(List.of("zone.travel.cooldown"), travel());
        m_server.factions().wait(Duration.ofMinutes(1));
        travel();
        assertEquals(new BigDecimal("998000"), money());
    }

    @Test
    void aRestartKeepsTheHourBetweenTwoTeleports()
    {
        travel();
        m_server.zones().save();
        m_travel = create(m_server.reload(m_server.factions().factions()));
        m_server.factions().wait(Duration.ofMinutes(59));
        assertEquals(List.of("zone.travel.cooldown"), travel());
        m_server.factions().wait(Duration.ofMinutes(1));
        travel();
        assertEquals(new BigDecimal("998000"), money());
    }

    @Test
    void aCrashForgetsTheTeleportThatWasNotSaved()
    {
        m_server.zones().save();
        travel();
        m_travel = create(m_server.reload(m_server.factions().factions()));
        travel();
        assertEquals(new BigDecimal("998000"), money());
    }

    @Test
    void aZoneThatIsLostCostsNothing()
    {
        m_server.zones().free(ZoneServer.HARBOR, m_server.now());
        assertEquals(List.of("zone.travel.not-owned"), travel());
        assertEquals(new BigDecimal("999000"), money());
    }

    @Test
    void thePlayerLearnsWhyTheTeleportIsRefused()
    {
        m_isFree = false;
        assertEquals(List.of("zone.travel.busy"), travel());
        m_isFree = true;
        m_server.economy().wallet().set(m_wolf, "499");
        assertEquals(List.of("faction.refused.pocket-empty"), travel());
        m_server.file().remove(ZoneServer.HARBOR);
        m_server.file().create(ZoneServer.HARBOR, BlockPlace.of(m_server.center()), 5);
        assertEquals(List.of("zone.travel.no-arrival"), travel());
        PlayerMock bear = m_server.lead("Ben", "Ours");
        m_server.own(bear);
        m_server.file().put(m_server.harbor().withArrival(BlockPlace.of(m_server.center())));
        EconomyServer.read(bear);
        m_travel.start(bear, m_server.harbor());
        assertEquals(List.of("faction.refused.perk-missing"), EconomyServer.read(bear));
    }

    private ZoneTravel create(Zones _zones)
    {
        return new ZoneTravel(m_server.file(), _zones, m_server.factions().factions(), m_server.economy().wallet(),
                new Travels(m_server.economy().plugin(), m_server.messages()), player -> m_isFree, m_server.messages(),
                m_server.factions().clock());
    }

    private List<String> travel()
    {
        m_travel.start(m_wolf, m_server.harbor());
        return EconomyServer.read(m_wolf);
    }

    private BigDecimal money()
    {
        return m_server.economy().wallet().balance(m_wolf);
    }
}
