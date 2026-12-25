package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ModCommandTest
{
    private StaffModeServer m_server;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_commands = new CommandRunner(new ModCommand(new CommandSupport(TestMessages.create(), null), m_server.mode()));
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void aModeratorEntersAndLeaves() throws CommandSyntaxException
    {
        PlayerMock moderator = m_server.joinStaff("Anna");

        assertEquals(List.of("staff.mode.entered"), m_commands.run(moderator, "mod"));
        assertEquals(List.of("staff.mode.left"), m_commands.run(moderator, "mod off"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"mod", "mod off"})
    void refusesTheConsoleAndThePlayersWithoutPermission(String _command) throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_server.join("Ben"), _command));
        assertEquals(List.of("command.players-only"), m_commands.run(m_server.get().getConsoleSender(), _command));
    }
}
