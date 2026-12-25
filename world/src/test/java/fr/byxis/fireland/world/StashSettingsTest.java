package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.world.stash.Find;
import fr.byxis.fireland.world.stash.StashArea;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class StashSettingsTest
{
    private static final Set<String> ITEMS = Set.of("shovel", "marble", "makarov", "magazine_makarov");
    private static final String VALID = """
            worlds: { world: { count: 150, radius: 3000 } }
            distance: 100
            player-distance: 64
            ground: [GRAVEL, "#anvil"]
            shovel: shovel
            uses: 20
            seconds: 6
            noise: 30
            old-after-days: 3
            disappears-after-days: 5
            finds:
              marble: { chance: 97, items: { marble: 1 } }
              pistol: { chance: 3, items: { makarov: 1, magazine_makarov: 2 } }
            old-finds:
              treasure: { chance: 100, items: { makarov: 1 } }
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

    private StashSettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, StashSettings.FILE, _content,
                (folder, resources) -> StashSettings.load(folder, resources, ITEMS::contains));
    }

    @Test
    void readsEveryValue() throws IOException
    {
        assertEquals(new StashSettings(Map.of("world", new StashArea(150, 3000)), 100, 64,
                Set.of(Material.GRAVEL, Material.ANVIL, Material.CHIPPED_ANVIL, Material.DAMAGED_ANVIL), "shovel", 20, 6, 30, Duration.ofDays(3), Duration.ofDays(5),
                List.of(new Find("marble", 97, Map.of("marble", 1)),
                        new Find("pistol", 3, Map.of("makarov", 1, "magazine_makarov", 2))),
                List.of(new Find("treasure", 100, Map.of("makarov", 1)))), load(VALID));
    }

    @Test
    void theStashesOfTheShippedFileAreOnlyInTheEarth()
    {
        Set<Material> ground = StashSettings.load(m_folder, getClass().getClassLoader(), item -> true).ground();

        assertTrue(ground.containsAll(Set.of(Material.GRASS_BLOCK, Material.COARSE_DIRT, Material.PODZOL)));
        assertFalse(ground.contains(Material.SAND));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            distance: 100       | distances: 100      | distances
            distance: 100       | distance: far       | distance
            count: 150          | count: -1           | worlds.world.count
            radius: 3000        | radius: 0           | worlds.world.radius
            GRAVEL              | BREAD               | ground
            shovel: shovel      | shovel: spade       | shovel
            uses: 20            | uses: 0             | uses
            seconds: 6          | seconds: 0          | seconds
            noise: 30           | noise: -1           | noise
            old-after-days: 3   | old-after-days: 5   | disappears-after-days
            chance: 100         | chance: 99          | old-finds
            chance: 97          | chance: 96          | finds
            chance: 3           | chance: 0           | finds.pistol.chance
            { makarov: 1        | { luger: 1          | finds.pistol.items.luger
            { marble: 1 }       | { marble: 65 }      | finds.marble.items.marble
            { marble: 1 }       | { }                 | finds.marble.items
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("stashes.yml: " + _expected + " "), error.getMessage());
    }
}
