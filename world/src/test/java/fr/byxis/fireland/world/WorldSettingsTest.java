package fr.byxis.fireland.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ShippedFiles;
import fr.byxis.fireland.world.ambience.AmbientSoundSettings;
import fr.byxis.fireland.world.ambience.LootSound;
import fr.byxis.fireland.world.protection.Protection;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;
import org.bukkit.entity.EntityType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockbukkit.mockbukkit.MockBukkit;

class WorldSettingsTest
{
    private static final String VALID = """
            night: { worlds: [world] }
            ambient-sounds: { sound: ambient.cave, period-seconds: 100, day-chance: 10, night-chance: 30 }
            loot-sounds:
              crate: { blocks: [DEAD_FIRE_CORAL], sound: block.chest.open, pitch: 0.8 }
            protection: { worlds: [world, bunker], blocks: [FURNACE, "#anvil"], creatures: [PHANTOM] }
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

    private WorldSettings load(String _content) throws IOException
    {
        return ShippedFiles.read(m_folder, WorldSettings.FILE, _content, WorldSettings::load);
    }

    @Test
    void readsEveryValue() throws IOException
    {
        WorldSettings settings = load(VALID);

        assertEquals(new WorldSettings(Set.of("world"), new AmbientSoundSettings("ambient.cave", 100, 10, 30),
                Map.of(Material.DEAD_FIRE_CORAL, new LootSound("block.chest.open", 0.8f)),
                new Protection(Set.of("world", "bunker"),
                        Set.of(Material.FURNACE, Material.ANVIL, Material.CHIPPED_ANVIL, Material.DAMAGED_ANVIL),
                        Set.of(EntityType.PHANTOM))), settings);
        assertEquals(Set.of("world", "bunker"), settings.worlds());
    }

    @Test
    void theShippedFileBlocksTheWorkstations()
    {
        Set<Material> blocks = WorldSettings.load(m_folder, getClass().getClassLoader()).protection().blocks();

        assertTrue(blocks.containsAll(Set.of(Material.SMITHING_TABLE, Material.STONECUTTER, Material.LOOM,
                Material.CARTOGRAPHY_TABLE)));
    }

    @Test
    void theShippedFileBlocksEveryFamily()
    {
        Set<Material> blocks = WorldSettings.load(m_folder, getClass().getClassLoader()).protection().blocks();

        assertTrue(blocks.containsAll(Set.of(Material.RED_SHULKER_BOX, Material.SHULKER_BOX, Material.CHIPPED_ANVIL,
                Material.LIME_BED, Material.POTTED_FERN, Material.FLOWER_POT, Material.CAVE_VINES_PLANT)));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            night: {           | nights: {          | nights
            { worlds: [world] }| { }                | night.worlds
            period-seconds: 100| period-seconds: 0  | ambient-sounds.period-seconds
            day-chance: 10     | day-chance: 101    | ambient-sounds.day-chance
            night-chance: 30   | night-chance: x    | ambient-sounds.night-chance
            sound: ambient.cave| sound: ''          | ambient-sounds.sound
            DEAD_FIRE_CORAL    | DEAD_CORAL         | loot-sounds.crate.blocks
            pitch: 0.8         | pitch: 3           | loot-sounds.crate.pitch
            FURNACE            | BREAD              | protection.blocks
            #anvil             | #anvils            | protection.blocks
            #anvil             | #an vil            | protection.blocks
            [PHANTOM]          | [GHOST]            | protection.creatures
            [PHANTOM]          | PHANTOM            | protection.creatures
            """)
    void refusesAMistakeAndNamesIt(String _right, String _wrong, String _expected)
    {
        Exception error = assertThrows(IllegalStateException.class, () -> load(VALID.replace(_right, _wrong)));

        assertTrue(error.getMessage().startsWith("world.yml: " + _expected), error.getMessage());
    }

    @Test
    void refusesTwoSoundsForABlock()
    {
        String twice = VALID.replace("protection:",
                "  bag: { blocks: [DEAD_FIRE_CORAL], sound: gun.hud.bag_open, pitch: 1 }\nprotection:");

        assertThrows(IllegalStateException.class, () -> load(twice));
    }
}
