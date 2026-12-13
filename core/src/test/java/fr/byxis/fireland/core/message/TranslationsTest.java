package fr.byxis.fireland.core.message;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TranslationsTest
{
    private static final MessageKey GREETING = () -> "greeting";
    private static final MessageKey FAREWELL = () -> "farewell";

    @TempDir
    private Path m_shipped;
    @TempDir
    private Path m_root;
    private Path m_folder;

    @BeforeEach
    void setUp() throws IOException
    {
        m_folder = m_root.resolve("Fireland");
        Files.writeString(m_shipped.resolve("messages_fr.yml"), "greeting: Salut à tous\nfarewell: Au revoir\n");
        Files.writeString(m_shipped.resolve("messages_en.yml"), "greeting: Hello\nfarewell: Goodbye\n");
    }

    private Translations load() throws IOException
    {
        try (URLClassLoader resources = new URLClassLoader(new URL[] {m_shipped.toUri().toURL()}, null))
        {
            return Translations.load(m_folder, resources);
        }
    }

    @Test
    void createsTheMissingFiles() throws IOException
    {
        Translations translations = load();

        assertEquals("Salut à tous", translations.find(GREETING, Language.FRENCH));
        assertEquals("Hello", translations.find(GREETING, Language.ENGLISH));
        assertTrue(Files.exists(m_folder.resolve("messages_fr.yml")));
        assertTrue(Files.exists(m_folder.resolve("messages_en.yml")));
    }

    @Test
    void keepsTheEditedTextsAndCompletesTheMissingOnes() throws IOException
    {
        Files.createDirectories(m_folder);
        Files.writeString(m_folder.resolve("messages_en.yml"), "greeting: Welcome\n");

        Translations translations = load();

        assertEquals("Welcome", translations.find(GREETING, Language.ENGLISH));
        assertEquals("Goodbye", translations.find(FAREWELL, Language.ENGLISH));
        assertEquals("greeting: Welcome\n", Files.readString(m_folder.resolve("messages_en.yml")));
    }

    @Test
    void refusesABrokenFileAndNamesIt() throws IOException
    {
        Files.createDirectories(m_folder);
        Files.writeString(m_folder.resolve("messages_fr.yml"), "greeting: \"not closed\n");

        Exception error = assertThrows(IllegalStateException.class, this::load);

        assertTrue(error.getMessage().contains("messages_fr.yml"));
    }

    @Test
    void refusesAPluginWithoutMessageFiles() throws IOException
    {
        Files.delete(m_shipped.resolve("messages_en.yml"));

        assertThrows(IllegalStateException.class, this::load);
    }
}
