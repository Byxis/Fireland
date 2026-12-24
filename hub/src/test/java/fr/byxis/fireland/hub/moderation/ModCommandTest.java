package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.moderation.sheet.PlayerListMenu;
import fr.byxis.fireland.hub.moderation.sheet.PlayerSheets;
import fr.byxis.fireland.hub.moderation.sheet.SheetText;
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
        SheetText text = new SheetText(TestMessages.create());
        Watches watches = new Watches(m_server.mode(), (viewer, target) -> true, TestMessages.create());
        PlayerSheets sheets = new PlayerSheets(player -> null, null, text, watches::start, (viewer, items) ->
        {
        });
        m_commands = new CommandRunner(new ModCommand(new CommandSupport(TestMessages.create(), null), m_server.mode(),
                watches, new PlayerListMenu(player -> null, player -> false, sheets, text, watches::start,
                m_server.mode()::leave)));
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

    @Test
    void theCommandOpensTheListInsideTheMode() throws CommandSyntaxException
    {
        PlayerMock moderator = m_server.joinStaff("Anna");
        m_commands.run(moderator, "mod");

        assertEquals(List.of(), m_commands.run(moderator, "mod"));
        assertInstanceOf(Menu.class, moderator.getOpenInventory().getTopInventory().getHolder());
    }

    @Test
    void theSheetsAreOnlyInsideTheMode() throws CommandSyntaxException
    {
        PlayerMock moderator = m_server.joinStaff("Anna");
        m_server.join("Ben");

        assertEquals(List.of("staff.mode.outside"), m_commands.run(moderator, "mod see Ben"));
    }

    @Test
    void aNameEntersAndWatchesThePlayer() throws CommandSyntaxException
    {
        PlayerMock moderator = m_server.joinStaff("Anna");
        PlayerMock player = m_server.join("Ben");

        assertEquals(List.of("staff.mode.entered", "staff.mode.watching"), m_commands.run(moderator, "mod Ben"));
        assertEquals(player, moderator.getSpectatorTarget());
    }

    @ParameterizedTest
    @ValueSource(strings = {"mod", "mod off"})
    void refusesTheConsoleAndThePlayersWithoutPermission(String _command) throws CommandSyntaxException
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_server.join("Ben"), _command));
        assertEquals(List.of("command.players-only"), m_commands.run(m_server.get().getConsoleSender(), _command));
    }
}
