package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Tag;

/**
 * Read a list of blocks. A name that starts with # is a whole family of blocks.
 */
final class BlockNames
{
    private static final String FAMILY = "#";

    private BlockNames()
    {
    }

    /**
     * Read the blocks.
     *
     * @param _section the values that have the list
     * @param _key     the name of the list
     * @return the blocks, with those of each family
     * @throws IllegalStateException if a name is wrong
     */
    static Set<Material> read(FileSection _section, String _key)
    {
        return _section.texts(_key).stream()
                .flatMap(name -> read(_section, _key, name).stream())
                .collect(Collectors.toUnmodifiableSet());
    }

    private static Set<Material> read(FileSection _section, String _key, String _name)
    {
        if (_name.startsWith(FAMILY))
        {
            NamespacedKey key = NamespacedKey.fromString(_name.substring(FAMILY.length()).toLowerCase(Locale.ROOT));
            Tag<Material> family = key == null ? null : Bukkit.getTag(Tag.REGISTRY_BLOCKS, key, Material.class);
            _section.check(family != null, _key, "has " + _name + ", which is not a family of blocks");
            return family.getValues();
        }
        Material block = Material.getMaterial(_name);
        _section.check(block != null && block.isBlock(), _key, "has " + _name + ", which is not a block");
        return Set.of(block);
    }
}
