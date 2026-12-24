package fr.byxis.fireland.nest.file;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockbukkit.mockbukkit.MockBukkit;

class NestFilesTest
{
    private static final String MINIMUM = """
            name: { fr: Crypte, en: Crypt }
            icon: SKELETON_SKULL
            rating: 6
            rewards: {}
            places: { hall: 1 2 3, entrance: { world: world, at: 4 5 6 } }
            signals: { reset: 1 1 1, start: 2 2 2 }
            waves: { crypt1: { monster: Infecte, amount: 1, at: 1 2 3 } }
            """;

    @TempDir
    private Path m_folder;
    private NestFiles m_files;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_files = new NestFiles(m_folder, new NestReader(item -> true, monster -> true));
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void write(String _name, String _content) throws IOException
    {
        Files.writeString(m_folder.resolve(_name), _content);
    }

    @Test
    void readsOnlyTheFilesOfTheNests() throws IOException
    {
        write("crypte.yml", MINIMUM);
        write("notes.txt", "to do");

        assertEquals(Set.of("crypte"), m_files.readAll().keySet());
    }

    @Test
    void oneWrongFileDoesNotCloseTheOthers() throws IOException
    {
        write("crypte.yml", MINIMUM);
        write("abysses.yml", "name: [");
        write("Grand Hall.yml", MINIMUM);

        Map<String, NestReading> readings = m_files.readAll();

        assertTrue(readings.get("crypte").nest().isPresent());
        assertTrue(readings.get("abysses").mistakes().getFirst().startsWith("the file is not valid YAML"));
        assertEquals(List.of("the name of the file can only have small letters without accents, numbers and dashes"),
                readings.get("Grand Hall").mistakes());
    }

    @Test
    void tellsThatAFileIsMissing()
    {
        assertTrue(m_files.read("crypte").mistakes().getFirst().startsWith("the file cannot be read"));
    }
}
