package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.common.place.Place;
import java.util.Optional;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ReturnPlacesTest
{
    private StaffModeServer m_server;
    private ReturnPlaces m_places;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_places = new ReturnPlaces(m_server.terrain(), player -> m_server.respawn());
        m_player = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private Location at(double _height)
    {
        Location place = m_player.getLocation();
        place.setY(_height);
        return place;
    }

    private Optional<Location> find(double _height, GameMode _mode)
    {
        return m_places.find(m_player, new ReturnPoint(Optional.of(Place.of(at(_height))), _mode, Flight.NONE));
    }

    @Test
    void aPlayerWhoFallsComesBackToTheGround()
    {
        m_player.setLocation(at(120.5));

        assertEquals(at(64), m_places.choose(m_player));
    }

    @Test
    void aPlayerOnTheEdgeOfABlockStaysThere()
    {
        m_player.setLocation(at(120));
        m_server.terrain().build(120);

        assertEquals(at(120), m_places.choose(m_player));
    }

    @Test
    void aPlayerWhoFliesComesBackInTheAir()
    {
        m_player.setLocation(at(120.5));
        m_player.setAllowFlight(true);
        m_player.setFlying(true);

        assertEquals(at(120.5), m_places.choose(m_player));
    }

    @Test
    void aPlayerAboveTheVoidComesBackToTheirRespawnPoint()
    {
        m_server.terrain().removeGround();

        assertEquals(m_server.respawn(), m_places.choose(m_player));
    }

    @Test
    void aFreePlaceIsKeptExactly()
    {
        assertEquals(Optional.of(at(64.5)), find(64.5, GameMode.SURVIVAL));
    }

    @Test
    void thePlaceIsAboveWhatWasBuilt()
    {
        m_server.terrain().build(67);

        assertEquals(Optional.of(at(67)), find(64.5, GameMode.SURVIVAL));
    }

    @Test
    void thereIsNoPlaceUnderBlocksUpToTheSky()
    {
        m_server.terrain().build(10_000);

        assertEquals(Optional.empty(), find(64, GameMode.SURVIVAL));
    }

    @Test
    void aSpectatorComesBackInsideTheBlocks()
    {
        m_server.terrain().build(67);

        assertEquals(Optional.of(at(64)), find(64, GameMode.SPECTATOR));
    }

    @Test
    void aPlaceThatWasNotReadIsNotFound()
    {
        assertEquals(Optional.empty(), m_places.find(m_player, ReturnPoint.UNKNOWN));
    }
}
