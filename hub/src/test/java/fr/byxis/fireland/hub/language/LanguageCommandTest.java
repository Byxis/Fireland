package fr.byxis.fireland.hub.language;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.hub.CommandRunner;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.player.HubPlayer;
import fr.byxis.fireland.hub.player.MemoryHubPlayers;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class LanguageCommandTest
{
    private final Languages m_languages = new Languages();
    private PlayerMock m_player;
    private MemoryHubPlayers m_players;
    private CommandRunner m_commands;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer();
        m_player.addAttachment(MockBukkit.createMockPlugin(), HubPermission.LANGUAGE_CHOOSE.path(), true);
        m_players = new MemoryHubPlayers();
        m_players.connect(m_player.getUniqueId(), m_player.getName());
        m_languages.follow(player -> m_players.store().find(player).flatMap(HubPlayer::language));
        m_commands = new CommandRunner(
                new LanguageCommand(new CommandSupport(TestMessages.create(), null), m_players.store()));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @Test
    void changesTheLanguageAtOnceThenFollowsTheGameAgain() throws CommandSyntaxException
    {
        assertEquals(List.of("language.changed"), m_commands.run(m_player, "language en"));
        assertEquals(Language.ENGLISH, m_languages.of(m_player));

        assertEquals(List.of("language.automatic"), m_commands.run(m_player, "language auto"));
        assertEquals(Language.FRENCH, m_languages.of(m_player));
    }

    @Test
    void savesTheChoiceWithoutWaitingForTheWorld() throws CommandSyntaxException
    {
        m_commands.run(m_player, "language en");

        assertEquals(LanguageChoice.ENGLISH, m_players.readSaved(m_player.getUniqueId()).languageChoice());
    }

    @Test
    void refusesAnUnknownLanguage()
    {
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_player, "language de"));
        assertThrows(CommandSyntaxException.class, () -> m_commands.run(m_player, "language"));
    }
}
