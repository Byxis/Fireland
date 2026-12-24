package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BuildSettingsTest
{
    @TempDir
    private Path m_folder;

    private BuildSettings load()
    {
        return BuildSettings.load(m_folder, getClass().getClassLoader());
    }

    @Test
    void readsTheShippedFile()
    {
        BuildSettings settings = load();

        assertEquals("build", settings.world());
        assertEquals(Set.of("world"), settings.closedWorlds());
        assertTrue(settings.plugins().contains("worldedit"));
        assertTrue(settings.commands().contains("build"));
        assertEquals("world", settings.map());
        assertEquals(100_000, settings.operationLimit());
        assertEquals(256, settings.zoneLimit());
    }

    @ParameterizedTest
    @CsvSource({"'closed-worlds: [world]', 'closed-worlds: [build]', closed-worlds",
            "'operation-limit: 100000', 'operation-limit: 0', operation-limit",
            "'map: world', 'map: other', map",
            "'zone-limit: 256', 'zone-limit: 0', zone-limit",
            "'world: build', 'word: build', word"})
    void refusesAMistakeWithTheNameOfTheValue(String _right, String _wrong, String _key) throws IOException
    {
        load();
        Path file = m_folder.resolve(BuildSettings.FILE);
        Files.writeString(file, Files.readString(file).replace(_right, _wrong));

        String message = assertThrows(IllegalStateException.class, this::load).getMessage();

        assertTrue(message.contains(BuildSettings.FILE) && message.contains(_key), message);
    }
}
