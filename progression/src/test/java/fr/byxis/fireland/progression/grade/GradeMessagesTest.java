package fr.byxis.fireland.progression.grade;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class GradeMessagesTest
{
    @TempDir
    private Path m_folder;

    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_player = MockBukkit.mock().addPlayer("Anna");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private GradeMessages load()
    {
        return GradeMessages.load(m_folder, getClass().getClassLoader());
    }

    private void buy(String... _grades)
    {
        for (String grade : _grades)
        {
            m_player.addAttachment(MockBukkit.createMockPlugin("Shop" + grade), "fireland.message." + grade, true);
        }
    }

    private Optional<String> find(GradeMessages _messages, String _message)
    {
        return _messages.find(m_player, _message, "Anna", "Ben").map(PlainTextComponentSerializer.plainText()::serialize);
    }

    @Test
    void theHighestPaidRankGivesTheMessage()
    {
        assertTrue(find(load(), GradeMessages.JOIN).isEmpty());
        buy("mercenaire", "veteran");

        assertEquals(Optional.of("Le vétéran Anna rejoint le champ de bataille"), find(load(), GradeMessages.JOIN));
        assertEquals(Optional.of("Le vétéran Anna a été éliminé par Ben au combat"),
                find(load(), GradeMessages.PLAYER_KILL));
    }

    @Test
    void aChangeIsWrittenInTheFile()
    {
        buy("admin");

        assertTrue(load().change("admin", "fall", "<red><player> est tombé"));
        assertEquals(Optional.of("Anna est tombé"), find(load(), "fall"));
        assertFalse(load().change("admin", "falling", "text"));
        assertFalse(load().change("nobody", "fall", "text"));
    }

    @Test
    void linksAreNotAllowed()
    {
        buy("admin");
        GradeMessages messages = load();
        messages.change("admin", "fall", "<click:run_command:'/stop'>Click</click>");

        Component text = messages.find(m_player, "fall", "Anna", "").orElseThrow();

        assertNull(text.clickEvent());
        assertTrue(text.children().stream().allMatch(child -> child.clickEvent() == null));
    }

    @Test
    void anUnknownMessageStopsTheStart() throws IOException
    {
        Files.writeString(m_folder.resolve("rank-messages.yml"), "admin: { jion: \"text\" }\n");

        assertTrue(assertThrows(IllegalStateException.class, this::load).getMessage()
                .startsWith("rank-messages.yml: admin.jion"));
    }
}
