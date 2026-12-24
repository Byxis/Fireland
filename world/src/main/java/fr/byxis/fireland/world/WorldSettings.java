package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.world.ambience.AmbientSoundSettings;
import fr.byxis.fireland.world.ambience.LootSound;
import fr.byxis.fireland.world.protection.Protection;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;
import org.bukkit.entity.EntityType;

/**
 * The values of {@code world.yml}.
 *
 * @param nightWorlds   the names of the worlds where the night is announced
 * @param ambientSounds when the ambient sound is played
 * @param lootSounds    the sound of each block used as a container
 * @param protection    the blocked blocks and creatures
 */
public record WorldSettings(Set<String> nightWorlds, AmbientSoundSettings ambientSounds,
                            Map<Material, LootSound> lootSounds, Protection protection)
{
    /** The name of the file. */
    public static final String FILE = "world.yml";

    private static final String FAMILY = "#";
    private static final String BLOCKS = "blocks";
    private static final String CREATURES = "creatures";
    private static final int PERCENT = 100;
    private static final double LOWEST_PITCH = 0.5;
    private static final double HIGHEST_PITCH = 2;

    /**
     * Copy the collections.
     */
    public WorldSettings
    {
        nightWorlds = Set.copyOf(nightWorlds);
        lootSounds = Map.copyOf(lootSounds);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static WorldSettings load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly("night", "ambient-sounds", "loot-sounds", "protection");
        FileSection night = file.section("night");
        night.allowOnly("worlds");
        return new WorldSettings(Set.copyOf(night.texts("worlds")), readAmbientSounds(file.section("ambient-sounds")),
                readLootSounds(file.section("loot-sounds")), readProtection(file.section("protection")));
    }

    /**
     * Get every world named in the file.
     *
     * @return the names
     */
    public Set<String> worlds()
    {
        Set<String> worlds = new HashSet<>(nightWorlds);
        worlds.addAll(protection.worlds());
        return worlds;
    }

    private static AmbientSoundSettings readAmbientSounds(FileSection _section)
    {
        _section.allowOnly("sound", "period-seconds", "day-chance", "night-chance");
        return new AmbientSoundSettings(_section.requiredText("sound"), _section.number("period-seconds", 1),
                _section.number("day-chance", 0, PERCENT), _section.number("night-chance", 0, PERCENT));
    }

    private static Map<Material, LootSound> readLootSounds(FileSection _section)
    {
        Map<Material, LootSound> sounds = new HashMap<>();
        for (String name : _section.keys())
        {
            FileSection values = _section.section(name);
            values.allowOnly(BLOCKS, "sound", "pitch");
            LootSound sound = new LootSound(values.requiredText("sound"),
                    (float) values.decimal("pitch", LOWEST_PITCH, HIGHEST_PITCH));
            readBlocks(values).forEach(block ->
                    values.check(sounds.put(block, sound) == null, BLOCKS, "has " + block + ", which already has a sound"));
        }
        return sounds;
    }

    private static Protection readProtection(FileSection _section)
    {
        _section.allowOnly("worlds", BLOCKS, CREATURES);
        return new Protection(Set.copyOf(_section.texts("worlds")), readBlocks(_section), readCreatures(_section));
    }

    private static Set<Material> readBlocks(FileSection _section)
    {
        return _section.texts(BLOCKS).stream()
                .flatMap(name -> readBlock(_section, name).stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Set<Material> readBlock(FileSection _section, String _name)
    {
        if (_name.startsWith(FAMILY))
        {
            NamespacedKey key = NamespacedKey.fromString(_name.substring(FAMILY.length()).toLowerCase(Locale.ROOT));
            Tag<Material> family = key == null ? null : Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
            _section.check(family != null, BLOCKS, "has " + _name + ", which is not a family of blocks");
            return family.getValues();
        }
        Material block = Material.getMaterial(_name);
        _section.check(block != null && block.isBlock(), BLOCKS, "has " + _name + ", which is not a block");
        return Set.of(block);
    }

    private static Set<EntityType> readCreatures(FileSection _section)
    {
        List<String> names = _section.texts(CREATURES);
        Set<EntityType> creatures = Arrays.stream(EntityType.values())
                .filter(type -> names.contains(type.name()))
                .collect(Collectors.toUnmodifiableSet());
        names.forEach(name -> _section.check(creatures.stream().anyMatch(type -> type.name().equals(name)), CREATURES,
                "has " + name + ", which is not a creature"));
        return creatures;
    }
}
