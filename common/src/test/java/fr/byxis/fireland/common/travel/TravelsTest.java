package fr.byxis.fireland.common.travel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.plugin.PluginMock;

class TravelsTest
{
    private static final int SECONDS = 10;

    private ServerMock m_server;
    private PluginMock m_plugin;
    private PlayerMock m_player;
    private Location m_destination;
    private Travels m_travels;
    private boolean m_isAllowed = true;
    private int m_arrivals;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_plugin = MockBukkit.createMockPlugin();
        m_player = new ConnectedPlayer(m_server);
        m_server.addPlayer(m_player);
        m_player.setGameMode(GameMode.SURVIVAL);
        m_destination = m_player.getLocation().add(100, 0, 0);
        m_travels = new Travels(m_plugin, TestMessages.create());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Trip trip()
    {
        return new Trip(m_destination, SECONDS, () -> m_isAllowed, () -> m_arrivals++);
    }

    private void waitFor(int _seconds)
    {
        m_server.getScheduler().performTicks(_seconds * Travels.TICKS_PER_SECOND);
    }

    private boolean hasArrived()
    {
        return m_player.getLocation().equals(m_destination);
    }

    private List<String> messages()
    {
        List<String> texts = new ArrayList<>();
        for (Component text = m_player.nextComponentMessage(); text != null; text = m_player.nextComponentMessage())
        {
            texts.add(PlainTextComponentSerializer.plainText().serialize(text).replace("prefix", ""));
        }
        return texts;
    }

    @Test
    void leavesWhenTheWaitIsOver()
    {
        m_travels.start(m_player, trip());

        waitFor(SECONDS - 1);
        assertFalse(hasArrived());
        waitFor(2);

        assertTrue(hasArrived());
        assertEquals(1, m_arrivals);
        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void remindsTheTimeLeft()
    {
        m_travels.start(m_player, trip());

        waitFor(SECONDS + 1);

        assertEquals(List.of("travel.countdown", "travel.countdown", "travel.countdown", "travel.countdown",
                "travel.countdown", "travel.departure"), messages());
    }

    @Test
    void stopsWhenThePlayerMoves()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        messages();
        m_player.setLocation(m_player.getLocation().add(1, 0, 0));

        waitFor(SECONDS);

        assertFalse(hasArrived());
        assertEquals(List.of("travel.cancelled"), messages());
        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void goesOnWhenThePlayerTurnsTheHead()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        m_player.setLocation(m_player.getLocation().setRotation(90, 45));

        waitFor(SECONDS);

        assertTrue(hasArrived());
    }

    @Test
    void stopsWhenThePlayerDies()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        m_player.setHealth(0);

        waitFor(SECONDS);

        assertEquals(0, m_arrivals);
    }

    @Test
    void stopsWhenThePlayerDisconnects()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        m_player.disconnect();

        waitFor(SECONDS);

        assertEquals(0, m_arrivals);
        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void doesNotStartWhenItIsNotAllowed()
    {
        m_isAllowed = false;

        m_travels.start(m_player, trip());

        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void stopsWhenItIsNoLongerAllowed()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        m_isAllowed = false;

        waitFor(SECONDS);

        assertFalse(hasArrived());
        assertEquals(0, m_arrivals);
        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void refusesASecondTrip()
    {
        m_travels.start(m_player, trip());
        waitFor(1);
        messages();

        m_travels.start(m_player, trip());

        assertEquals(List.of("travel.already-started"), messages());
        waitFor(SECONDS);
        assertEquals(1, m_arrivals);
    }

    @Test
    void doesNothingOnArrivalWhenTheGameRefusesTheTeleport()
    {
        m_server.getPluginManager().registerEvents(new Listener()
        {
            @EventHandler
            void onTeleport(PlayerTeleportEvent _event)
            {
                _event.setCancelled(true);
            }
        }, m_plugin);

        m_travels.start(m_player, trip());
        waitFor(SECONDS + 1);

        assertEquals(0, m_arrivals);
        assertEquals("travel.failed", messages().getLast());
    }

    @Test
    void cancelsATripWithoutAMessage()
    {
        m_travels.start(m_player, trip());
        waitFor(3);
        messages();

        m_travels.cancel(m_player);
        waitFor(SECONDS);

        assertFalse(hasArrived());
        assertFalse(m_travels.isTraveling(m_player));
        assertEquals(List.of(), messages());
    }

    @Test
    void cancelsNothingForAPlayerWhoDoesNotTravel()
    {
        m_travels.cancel(m_player);

        assertFalse(m_travels.isTraveling(m_player));
    }

    @Test
    void doesNotWaitInCreativeMode()
    {
        m_player.setGameMode(GameMode.CREATIVE);

        m_travels.start(m_player, trip());

        assertTrue(hasArrived());
        assertEquals(1, m_arrivals);
    }

    private static final class ConnectedPlayer extends PlayerMock
    {
        private ConnectedPlayer(ServerMock _server)
        {
            super(_server, "Anna");
        }

        @Override
        public boolean isConnected()
        {
            return isOnline();
        }
    }
}
