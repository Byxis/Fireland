package fr.byxis.fireland.hub.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.BroadcastServer;
import fr.byxis.fireland.hub.HubMessage;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.bossbar.BossBar;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class PlannedRestartTest
{
    private static final Duration DELAY = Duration.ofMinutes(10);
    private static final Duration MOMENT = Duration.ofMinutes(5);

    private final MovableClock m_clock = new MovableClock();
    private int m_restarts;
    private ServerMock m_server;
    private PlayerMock m_player;
    private PlannedRestart m_restart;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock(new BroadcastServer());
        m_player = m_server.addPlayer();
        m_restart = new PlannedRestart(m_server, () -> m_restarts++, TestMessages.create(),
                new RestartSettings(List.of(MOMENT)), m_clock);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void runAfter(Duration _duration)
    {
        m_clock.advance(_duration);
        m_restart.run();
    }

    private static BossBar barOf(PlayerMock _player)
    {
        assertEquals(1, _player.getBossBars().size());
        return _player.getBossBars().iterator().next();
    }

    private void assertReceived(HubMessage... _messages)
    {
        assertEquals(Stream.of(_messages).map(HubMessage::path).toList(), CommandRunner.messages(m_player));
    }

    @Test
    void announcesTheRestartAndShowsItsBar()
    {
        m_restart.plan(DELAY);

        assertReceived(HubMessage.RESTART_ANNOUNCED);
        assertEquals(1, barOf(m_player).progress());
        assertEquals(BossBar.Color.GREEN, barOf(m_player).color());
    }

    @Test
    void announcesAMomentOnce()
    {
        m_restart.plan(DELAY);
        assertReceived(HubMessage.RESTART_ANNOUNCED);

        runAfter(MOMENT);
        assertReceived(HubMessage.RESTART_ANNOUNCED);
        assertEquals(0.5f, barOf(m_player).progress());

        runAfter(Duration.ofSeconds(1));
        assertReceived();
    }

    @Test
    void turnsTheBarRedAtTheEndAndGreenForTheNextRestart()
    {
        m_restart.plan(DELAY);
        runAfter(DELAY.minusSeconds(15));
        assertEquals(BossBar.Color.RED, barOf(m_player).color());

        m_restart.plan(DELAY);
        assertEquals(BossBar.Color.GREEN, barOf(m_player).color());
    }

    @Test
    void showsTheBarToAPlayerWhoConnectsDuringTheCountdown()
    {
        m_restart.plan(DELAY);
        PlayerMock late = m_server.addPlayer();

        runAfter(Duration.ofSeconds(1));

        assertEquals(1, late.getBossBars().size());
    }

    @Test
    void disconnectsEveryoneThenRestartsOnce()
    {
        m_restart.plan(DELAY);
        runAfter(DELAY.minusSeconds(1));
        assertEquals(0, m_restarts);

        runAfter(Duration.ofSeconds(1));
        runAfter(Duration.ofSeconds(1));

        assertTrue(m_server.getOnlinePlayers().isEmpty());
        assertEquals(1, m_restarts);
    }

    @Test
    void replacesThePlannedRestart()
    {
        m_restart.plan(DELAY);
        m_restart.plan(DELAY.multipliedBy(2));

        runAfter(DELAY);

        assertEquals(0, m_restarts);
        assertEquals(0.5f, barOf(m_player).progress());
    }

    @Test
    void cancelsAndHidesTheBar()
    {
        m_restart.plan(DELAY);
        assertReceived(HubMessage.RESTART_ANNOUNCED);

        assertTrue(m_restart.cancel());
        runAfter(DELAY);

        assertReceived(HubMessage.RESTART_CANCELLED);
        assertTrue(m_player.getBossBars().isEmpty());
        assertEquals(0, m_restarts);
    }

    @Test
    void tellsNobodyWhenThereIsNothingToCancel()
    {
        assertFalse(m_restart.cancel());

        assertReceived();
    }

    @Test
    void cannotBeCancelledOnceTheServerRestarts()
    {
        m_restart.plan(DELAY);
        runAfter(DELAY);

        assertFalse(m_restart.cancel());
    }
}
