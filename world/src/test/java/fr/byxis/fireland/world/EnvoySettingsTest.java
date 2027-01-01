package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.world.envoy.EnvoyKind;
import java.io.IOException;
import java.nio.file.Path;
import java.time.LocalTime;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class EnvoySettingsTest
{
    private static final String VALID = """
            time: "20:00"
            announcements-seconds-before: [60]
            minutes: 15
            level: 10
            block: WARPED_ROOTS
            daily:
              commands: ["say %player%"]
              lots: 2
              finds: &finds
                marble: { chance: 100, items: { marble: 1 } }
              rare-chance: 10
              rare: *finds
            ammo:
              commands: ["say ammo"]
              lots: 2
              finds: *finds
              rare-chance: 10
              rare: *finds
            saturday:
              commands: ["say big"]
              lots: 2
              finds: *finds
              rare-chance: 100
              rare: *finds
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

    private EnvoySettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, EnvoySettings.FILE, _content,
                (folder, resources) -> EnvoySettings.load(folder, resources, "marble"::equals));
    }

    @Test
    void readsEveryValue() throws IOException
    {
        EnvoySettings settings = load(VALID);

        assertEquals(LocalTime.of(20, 0), settings.time());
        assertEquals(Material.WARPED_ROOTS, settings.block());
        assertEquals(100, settings.loot().get(EnvoyKind.SATURDAY).rareChance());
    }

    @Test
    void theShippedFileIsValid()
    {
        EnvoySettings settings = EnvoySettings.load(m_folder, getClass().getClassLoader(), item -> true);

        assertEquals(10, settings.level());
    }

    @ParameterizedTest
    @CsvSource({
        "'time: \"20:00\"', 'time: eight'",
        "'block: WARPED_ROOTS', 'block: nothing'",
        "'chance: 100', 'chance: 99'",
        "'items: { marble: 1 }', 'items: { pearl: 1 }'",
        "'minutes: 15', 'minutes: 0'",
    })
    void refusesAWrongValue(String _valid, String _wrong)
    {
        assertThrows(IllegalStateException.class, () -> load(VALID.replace(_valid, _wrong)));
    }
}
