package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.hub.building.BuildServer;
import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import fr.byxis.fireland.hub.moderation.Terrain;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerJoinEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WallListenerTest implements Terrain
{
    private static final double START = 64;

    private final FakeMap m_map = new FakeMap();
    private BuildServer m_server;
    private WallListener m_listener;
    private PlayerMock m_player;
    private double m_roof = 70;

    @BeforeEach
    void setUp()
    {
        m_server = new BuildServer();
        m_player = m_server.join("Anna");
        m_listener = new WallListener(m_server.plugin(), "world", m_map, new ReturnPlaces(this, player -> m_server.respawn()));
        m_map.finish(Optional.of(new PlannedUpdate("winter", false)));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Override
    public Optional<Location> findGround(Location _from)
    {
        return Optional.of(_from);
    }

    @Override
    public boolean isBlocked(Player _player, Location _place)
    {
        return _place.getY() < m_roof;
    }

    private double heightAfterJoin()
    {
        m_listener.onJoin(new PlayerJoinEvent(m_player, Component.empty()));
        return m_player.getLocation().getY();
    }

    @Test
    void aPlayerInANewWallGoesAboveOnceForEachUpdate()
    {
        assertEquals(70, heightAfterJoin());

        m_roof = 80;
        assertEquals(70, heightAfterJoin());
        m_map.finish(Optional.of(new PlannedUpdate("winter", true)));
        assertEquals(80, heightAfterJoin());
    }

    @Test
    void aPlayerWithoutAnyFreePlaceRespawns()
    {
        m_roof = 10_000;

        heightAfterJoin();

        assertEquals(m_server.respawn(), m_player.getLocation());
    }

    @Test
    void nobodyMovesWithoutAReason()
    {
        m_map.finish(Optional.empty());
        assertEquals(START, heightAfterJoin());
        m_map.finish(Optional.of(new PlannedUpdate("winter", false)));
        m_roof = 0;
        assertEquals(START, heightAfterJoin());
    }

    @Test
    void aSpectatorAndAPlayerElsewhereStay()
    {
        m_player.setGameMode(GameMode.SPECTATOR);
        assertEquals(START, heightAfterJoin());

        PlayerMock builder = m_server.join("Ben");
        builder.setLocation(new Location(m_server.buildWorld(), 0, START, 0));
        m_player = builder;
        assertEquals(START, heightAfterJoin());
    }
}
