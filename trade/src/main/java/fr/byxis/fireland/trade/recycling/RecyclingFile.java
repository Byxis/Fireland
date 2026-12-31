package fr.byxis.fireland.trade.recycling;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.items.ItemCategory;
import fr.byxis.fireland.trade.file.FileValues;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.inventory.EquipmentSlot;

/**
 * What the recycler gives back, read from {@code recycling.yml}.
 */
public final class RecyclingFile
{
    /** The name of the file. */
    public static final String NAME = "recycling.yml";

    private static final String CATEGORIES = "categories";
    private static final String ARMOR = "armor";
    private static final String ITEMS = "items";
    private static final Set<String> FILE_KEYS = Set.of(CATEGORIES, ARMOR, ITEMS);
    private static final Set<EquipmentSlot> ARMOR_SLOTS = Set.of(EquipmentSlot.HEAD, EquipmentSlot.CHEST,
            EquipmentSlot.LEGS, EquipmentSlot.FEET);

    private RecyclingFile()
    {
    }

    /**
     * Read the file of the server folder, written from the shipped one the first time.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the rules
     * @throws IllegalStateException if a yield is wrong
     */
    public static RecyclingRules load(Path _folder, ClassLoader _resources)
    {
        return read(ConfigurationFile.load(_folder, NAME, _resources));
    }

    /**
     * Read the rules of a file.
     *
     * @param _file the content of the file
     * @return the rules
     * @throws IllegalStateException if a key or a yield is wrong
     */
    public static RecyclingRules read(ConfigurationSection _file)
    {
        FileValues file = FileValues.of(NAME, "the file", _file, FILE_KEYS);
        Map<ItemCategory, List<Yield>> categories = readGroup(file, CATEGORIES,
                name -> choice(ItemCategory.class, name, "category of items"));
        Map<EquipmentSlot, List<Yield>> armors = readGroup(file, ARMOR, name ->
        {
            EquipmentSlot slot = choice(EquipmentSlot.class, name, "place where an armor is worn");
            if (!ARMOR_SLOTS.contains(slot))
            {
                throw new IllegalStateException(NAME + ": " + name + " is not a place where an armor is worn");
            }
            return slot;
        });
        Map<String, List<Yield>> items = readGroup(file, ITEMS, Function.identity());
        return new RecyclingRules(categories, armors, items);
    }

    private static <E extends Enum<E>> E choice(Class<E> _type, String _name, String _kind)
    {
        try
        {
            return Enum.valueOf(_type, _name.toUpperCase(Locale.ROOT));
        }
        catch (IllegalArgumentException e)
        {
            throw new IllegalStateException(NAME + ": " + _name + " is not a known " + _kind, e);
        }
    }

    private static <K> Map<K, List<Yield>> readGroup(FileValues _file, String _group, Function<String, K> _key)
    {
        Map<K, List<Yield>> yields = new HashMap<>();
        if (!_file.has(_group))
        {
            return yields;
        }
        ConfigurationSection section = _file.section(_group);
        for (String name : section.getKeys(false))
        {
            ConfigurationSection materials = section.getConfigurationSection(name);
            if (materials == null)
            {
                throw new IllegalStateException(NAME + ": " + name + " must be a list of materials");
            }
            FileValues values = FileValues.of(NAME, name, materials, materials.getKeys(false));
            List<Yield> list = new ArrayList<>();
            for (String material : materials.getKeys(false))
            {
                int[] range = values.range(material);
                values.check(range[1] >= range[0] && range[1] > 0, "gives from " + range[0] + " to " + range[1] + " " + material);
                list.add(new Yield(material, range[0], range[1]));
            }
            yields.put(_key.apply(name), List.copyOf(list));
        }
        return yields;
    }
}
