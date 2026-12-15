package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Language;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class QuestTextsTest
{
    @TempDir
    private Path m_folder;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private QuestBook shippedBook()
    {
        return QuestFile.load(m_folder, getClass().getClassLoader()).book();
    }

    private QuestTexts load()
    {
        return QuestTexts.load(m_folder, getClass().getClassLoader(), shippedBook());
    }

    private String description(String _quest, Language _language)
    {
        return PlainTextComponentSerializer.plainText()
                .serialize(load().description(shippedBook().get(_quest), _language));
    }

    @Test
    void showsTheAmountInTheLanguageOfThePlayer()
    {
        assertEquals("Tuez 20 infectés.", description("massacre-1", Language.FRENCH));
        assertEquals("Kill 20 infected.", description("massacre-1", Language.ENGLISH));
    }

    @Test
    void showsThePlace()
    {
        assertEquals("Turn the radio of the city back on at -708, 111, -424.",
                description("radio-3", Language.ENGLISH));
    }

    @Test
    void refusesAQuestWithoutText() throws IOException
    {
        Files.writeString(m_folder.resolve("quests.yml"), """
                quests:
                  a: { objective: craft, amount: 1 }
                  b: { objective: craft, amount: 1 }
                  c: { objective: craft, amount: 1 }
                  chests: { objective: craft, amount: 1 }
                bonus: { money: 0, tokens: 0 }
                """);

        Exception error = assertThrows(IllegalStateException.class, this::load);

        assertTrue(error.getMessage().startsWith("quests_fr.yml: a "), error.getMessage());
    }
}
