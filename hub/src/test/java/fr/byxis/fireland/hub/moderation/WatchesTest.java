package fr.byxis.fireland.hub.moderation;

import static fr.byxis.fireland.hub.moderation.StaffModeServer.assertReads;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WatchesTest
{
    private static final int MANY_CHECKS = 50;

    private StaffModeServer m_server;
    private Watches m_watches;
    private PlayerMock m_anna;
    private PlayerMock m_ben;
    private boolean m_isShown = true;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_watches = new Watches(m_server.mode(), (viewer, target) -> m_isShown, m_server.trace().get(),
                TestMessages.create());
        m_server.get().getPluginManager().registerEvents(new WatchListener(m_server.mode(), m_watches, (viewer, target) ->
        {
        }), m_server.plugin());
        m_anna = m_server.joinStaff("Anna");
        m_ben = m_server.join("Ben");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void watch()
    {
        m_watches.start(m_anna, m_ben);
        m_anna.setSpectatorTarget(m_ben);
    }

    private Location far()
    {
        return m_ben.getLocation().add(500, 0, 0);
    }

    @Test
    void entersTheModeAndSeesThroughTheEyesOfThePlayer()
    {
        m_watches.start(m_anna, m_ben);

        assertTrue(m_server.mode().isInside(m_anna.getUniqueId()));
        assertEquals(m_ben, m_anna.getSpectatorTarget());
    }

    @Test
    void goesToAFarPlayerBeforeSeeingThroughTheirEyes()
    {
        m_ben.setLocation(far());

        m_watches.start(m_anna, m_ben);

        assertEquals(m_ben.getLocation(), m_anna.getLocation());
        assertNull(m_anna.getSpectatorTarget());
        m_watches.run();
        assertEquals(m_ben, m_anna.getSpectatorTarget());
    }

    @Test
    void followsThePlayerIntoAnotherWorld()
    {
        watch();
        m_anna.setSpectatorTarget(null);
        m_ben.setLocation(new Location(m_server.get().addSimpleWorld("nest"), 5, 64, 5));

        m_watches.run();
        m_watches.run();

        assertEquals(m_ben.getWorld(), m_anna.getWorld());
        assertEquals(m_ben, m_anna.getSpectatorTarget());
    }

    @Test
    void givesUpWhenTheGameNeverShowsThePlayer()
    {
        m_isShown = false;

        m_watches.start(m_anna, m_ben);
        for (int check = 0; check < MANY_CHECKS; check++)
        {
            m_watches.run();
        }

        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void refusesToWatchOneself()
    {
        m_watches.start(m_anna, m_anna);

        assertReads(m_anna, "staff.mode.self");
        assertFalse(m_server.mode().isInside(m_anna.getUniqueId()));
    }

    @Test
    void tellsTheModeratorThatThePlayerLeft()
    {
        watch();
        CommandRunner.messages(m_anna);

        m_ben.disconnect();
        m_watches.run();

        assertReads(m_anna, "staff.mode.watched-left");
        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void stopsWhenThePlayerDies()
    {
        watch();

        m_ben.setHealth(0);
        m_watches.run();

        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void stopsWhenTheModeratorGoesElsewhere()
    {
        watch();

        m_anna.teleport(far());

        assertNull(m_watches.targetOf(m_anna));
    }

    @Test
    void stopsAtTheEndOfTheMode()
    {
        watch();

        m_server.mode().leave(m_anna);
        m_watches.run();

        assertNull(m_watches.targetOf(m_anna));
        assertEquals(GameMode.SURVIVAL, m_anna.getGameMode());
    }
}
