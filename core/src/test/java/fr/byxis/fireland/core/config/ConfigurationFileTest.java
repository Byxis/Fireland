package fr.byxis.fireland.core.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationFileTest
{
    private static final String NAME = "prices.yml";
    private static final String SHIPPED = "# The prices\nbread: 5\nwater: 2\n";

    @TempDir
    private Path m_jar;
    @TempDir
    private Path m_temporary;
    private Path m_folder;

    @BeforeEach
    void setUp() throws IOException
    {
        m_folder = m_temporary.resolve("Fireland");
        Files.writeString(m_jar.resolve(NAME), SHIPPED);
    }

    private YamlConfiguration load(String _name) throws IOException
    {
        try (URLClassLoader resources = new URLClassLoader(new URL[] {m_jar.toUri().toURL()}, null))
        {
            return ConfigurationFile.load(m_folder, _name, resources);
        }
    }

    private void edit(String _content) throws IOException
    {
        Files.createDirectories(m_folder);
        Files.writeString(m_folder.resolve(NAME), _content);
    }

    @Test
    void createsTheFileWithItsExplanations() throws IOException
    {
        assertEquals(5, load(NAME).getInt("bread"));
        assertEquals(SHIPPED, Files.readString(m_folder.resolve(NAME)));
    }

    @Test
    void keepsWhatTheAdministratorsChanged() throws IOException
    {
        edit("bread: 8\n");

        assertEquals(8, load(NAME).getInt("bread"));
        assertEquals("bread: 8\n", Files.readString(m_folder.resolve(NAME)));
    }

    @Test
    void givesTheShippedValueWhenOneIsMissing() throws IOException
    {
        edit("bread: 8\n");

        assertEquals(2, load(NAME).getInt("water"));
    }

    @Test
    void namesAFileThatIsNotValid() throws IOException
    {
        edit("bread: [8\n");

        Exception error = assertThrows(IllegalStateException.class, () -> load(NAME));
        assertTrue(error.getMessage().contains(NAME), error.getMessage());
    }

    @Test
    void namesAFileThatThePluginDoesNotContain()
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load("unknown.yml"));
        assertTrue(error.getMessage().contains("unknown.yml"), error.getMessage());
    }
}
