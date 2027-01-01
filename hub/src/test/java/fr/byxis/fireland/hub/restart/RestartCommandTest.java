package fr.byxis.fireland.hub.restart;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.core.command.CommandRunner;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.BroadcastServer;
import java.time.Duration;
import java.time.InstantSource;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.command.ConsoleCommandSenderMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class RestartCommandTest
{
    private ServerMock m_server;
    private ConsoleCommandSenderMock m_console;
    private PlannedRestart m_restart;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock(new BroadcastServer());
        m_console = m_server.getConsoleSender();
        Messages messages = TestMessages.create();
        m_restart = new PlannedRestart(m_server, RestartCommandTest::refuseToRestart, messages,
                new RestartSettings(List.of()), InstantSource.system());
        m_commands = new CommandRunner(new RestartCommand(m_restart, messages));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private static void refuseToRestart()
    {
        fail("The command only plans the restart");
    }

    @Test
    void plansThenCancels() throws CommandSyntaxException
    {
        PlayerMock player = m_server.addPlayer();

        assertEquals(List.of("restart.announced"), m_commands.run(m_console, "frestart 10"));
        assertEquals(List.of("restart.cancelled"), m_commands.run(m_console, "frestart stop"));
        assertEquals(List.of("restart.announced", "restart.cancelled"), CommandRunner.messages(player));
    }

    @Test
    void tellsOnlyTheAuthorThatNothingIsPlanned() throws CommandSyntaxException
    {
        PlayerMock player = m_server.addPlayer();

        assertEquals(List.of("restart.not-planned"), m_commands.run(m_console, "frestart stop"));
        assertTrue(CommandRunner.messages(player).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"frestart", "frestart 0", "frestart -5", "frestart 1441", "frestart 10 20", "frestart soon"})
    void refusesAMistakeAndPlansNothing(String _command)
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_console, _command));
        assertFalse(m_restart.cancel());
    }

    @Test
    void refusesAPlayerWithoutThePermission()
    {
        PlayerMock player = m_server.addPlayer();
        m_restart.plan(Duration.ofMinutes(1));

        assertThrows(CommandSyntaxException.class, () -> m_commands.run(player, "frestart stop"));
    }
}
