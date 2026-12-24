package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.world.door.Pass;
import fr.byxis.fireland.world.door.Reader;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class DoorSettingsTest
{
    private static final Set<String> ITEMS = Set.of("green_pass", "blue_pass", "yellow_pass", "red_pass");
    private static final String VALID = """
            worlds: [world]
            readers:
              DEAD_BRAIN_CORAL_WALL_FAN: { pass: blue_pass, shop: passb, seconds: 10 }
              DEAD_HORN_CORAL_WALL_FAN: { seconds: 2 }
            """;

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

    private DoorSettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, DoorSettings.FILE, _content,
                (folder, resources) -> DoorSettings.load(folder, resources, ITEMS::contains));
    }

    @Test
    void readsEveryValue() throws IOException
    {
        DoorSettings settings = load(VALID);

        assertEquals(new DoorSettings(Set.of("world"), Map.of(
                Material.DEAD_BRAIN_CORAL_WALL_FAN, new Reader(Optional.of(new Pass("blue_pass", "passb")), 10),
                Material.DEAD_HORN_CORAL_WALL_FAN, new Reader(Optional.empty(), 2))), settings);
    }

    @Test
    void theShippedFileHasTheFourPassesAndTheHand()
    {
        DoorSettings settings = DoorSettings.load(m_folder, getClass().getClassLoader(), ITEMS::contains);

        assertEquals(5, settings.readers().size());
        assertTrue(ITEMS.stream().allMatch(settings::isPass));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            worlds: [world]           | worlds: world | worlds
            readers:                  | reader:       | reader
            DEAD_BRAIN_CORAL_WALL_FAN | CARD_READER   | readers.CARD_READER
            pass: blue_pass           | pass: pink    | readers.DEAD_BRAIN_CORAL_WALL_FAN.pass
            'pass: blue_pass, '       | ''            | readers.DEAD_BRAIN_CORAL_WALL_FAN.shop
            'shop: passb, '           | ''            | readers.DEAD_BRAIN_CORAL_WALL_FAN.shop
            seconds: 10               | seconds: 0    | readers.DEAD_BRAIN_CORAL_WALL_FAN.seconds
            seconds: 2                | time: 2       | readers.DEAD_HORN_CORAL_WALL_FAN.time
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("doors.yml: " + _expected), error.getMessage());
    }
}
