package fr.byxis.fireland.world.safezone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.message.TestMessages;
import java.time.Duration;
import java.time.InstantSource;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class SafeZonesTest
{
    private static final int OUTSIDE = 5;
    private static final int HARBOR = 15;
    private static final int CAMP = 25;

    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private ServerMock m_server;
    private World m_world;
    private Protections m_protections;
    private SafeZones m_zones;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
        PluginMock plugin = MockBukkit.createMockPlugin();
        m_protections = new Protections(TestMessages.create(), InstantSource.system());
        m_zones = new SafeZones(SafeZonesTest::zoneAt, Set.of("world"), Duration.ofSeconds(30), m_protections,
                new AuctionAccess(plugin), m_events);
        m_server.getPluginManager().registerEvents(m_protections, plugin);
        m_server.getPluginManager().registerEvents(new SafeZoneListener(m_zones), plugin);
        m_player = m_server.addPlayer();
        m_player.setGameMode(GameMode.SURVIVAL);
        go(OUTSIDE);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static Optional<String> zoneAt(Location _location)
    {
        if (_location.getX() < 10 || _location.getX() >= 30)
        {
            return Optional.empty();
        }
        return Optional.of(_location.getX() < 20 ? "safe-zone_harbor" : "safe-zone_camp");
    }

    private void go(int _x)
    {
        m_player.teleport(new Location(m_world, _x, 64, 0));
        m_zones.check(m_player);
    }

    private List<String> entered()
    {
        return m_events.events().stream().map(event -> ((SafeZoneEnteredEvent) event).getZone()).toList();
    }

    private boolean canSell()
    {
        return m_player.hasPermission(AuctionAccess.PERMISSION);
    }

    @Test
    void recognizesTheRegionsByTheStartOfTheirName()
    {
        assertTrue(SafeZones.isSafeZone("safe-zone_harbor"));
        assertFalse(SafeZones.isSafeZone("harbor"));
        assertFalse(SafeZones.isSafeZone("near_safe-zone_harbor"));
    }

    @Test
    void thePositionTellsWhoIsInside()
    {
        assertFalse(m_zones.contains(m_player));

        m_player.teleport(new Location(m_world, HARBOR, 64, 0));

        assertTrue(m_zones.contains(m_player));
    }

    @Test
    void aPlayerOutsideIsNeitherProtectedNorAllowedToSell()
    {
        go(OUTSIDE);

        assertFalse(m_protections.isProtected(m_player));
        assertFalse(canSell());
        assertTrue(entered().isEmpty());
    }

    @Test
    void enteringAnnouncesTheZoneOnceAndOpensTheAuctions()
    {
        go(HARBOR);
        go(HARBOR + 1);

        assertEquals(List.of("safe-zone_harbor"), entered());
        assertTrue(canSell());
        assertFalse(m_protections.isProtected(m_player));
    }

    @Test
    void leavingProtectsAndClosesTheAuctions()
    {
        go(HARBOR);
        go(OUTSIDE);

        assertTrue(m_protections.isProtected(m_player));
        assertFalse(canSell());
    }

    @Test
    void comingBackEndsTheProtection()
    {
        go(HARBOR);
        go(OUTSIDE);
        go(HARBOR);

        assertFalse(m_protections.isProtected(m_player));
        assertEquals(List.of("safe-zone_harbor", "safe-zone_harbor"), entered());
    }

    @Test
    void goingToAZoneThatTouchesTheFirstOneIsNotAnExit()
    {
        go(HARBOR);
        go(CAMP);

        assertFalse(m_protections.isProtected(m_player));
        assertTrue(canSell());
        assertEquals(List.of("safe-zone_harbor", "safe-zone_camp"), entered());
    }

    @Test
    void leavingForAnotherWorldGivesNoProtection()
    {
        go(HARBOR);

        m_player.teleport(m_server.addSimpleWorld("essaim").getSpawnLocation());
        m_zones.check(m_player);

        assertFalse(m_protections.isProtected(m_player));
        assertFalse(canSell());
    }

    @ParameterizedTest
    @EnumSource(value = GameMode.class, names = {"CREATIVE", "SPECTATOR"})
    void aModeWithoutDamageNeedsNoProtection(GameMode _mode)
    {
        go(HARBOR);
        m_player.setGameMode(_mode);
        go(OUTSIDE);

        assertFalse(m_protections.isProtected(m_player));
        assertFalse(canSell());
    }

    @Test
    void aDisconnectionInsideIsNotAnExit()
    {
        go(HARBOR);

        m_player.disconnect();

        assertFalse(m_player.isInvulnerable());
        assertFalse(m_protections.isProtected(m_player));
        assertFalse(canSell());
    }

    @Test
    void aPlayerWhoComesBackInsideIsInTheZone()
    {
        go(HARBOR);
        m_player.disconnect();

        m_player.reconnect();

        assertEquals(List.of("safe-zone_harbor", "safe-zone_harbor"), entered());
        assertTrue(canSell());
    }
}
