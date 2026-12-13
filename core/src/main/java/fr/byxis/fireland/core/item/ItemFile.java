package fr.byxis.fireland.core.item;

import fr.byxis.fireland.core.config.ConfigurationFile;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.regex.Pattern;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Read the items from {@code items.yml}. A mistake stops the start of the plugin, and the error names the item.
 */
public final class ItemFile
{
    private static final String NAME = "items.yml";
    private static final String TRANSLATION_PREFIX = "item.fireland.";
    private static final String CUSTOM_ITEMS = "fireland";
    private static final Map<String, MechanicsKind> MECHANICS_ITEMS = Map.of(
            "weapons", MechanicsKind.WEAPON,
            "magazines", MechanicsKind.MAGAZINE,
            "bullets", MechanicsKind.BULLET,
            "attachments", MechanicsKind.ATTACHMENT);
    private static final Set<String> CUSTOM_KEYS = Set.of("category", "material", "model", "stack", "name", "lore");
    private static final Set<String> MECHANICS_KEYS = Set.of("category", "title");
    private static final Pattern IDENTIFIER = Pattern.compile("[a-z0-9_]+");
    private static final int LARGEST_STACK = 99;

    private final Map<String, ItemCategory> m_categories = new HashMap<>();
    private final Map<String, CustomItem> m_customItems = new HashMap<>();
    private final Map<String, MechanicsItem> m_mechanicsItems = new HashMap<>();

    private ItemFile(YamlConfiguration _file)
    {
        _file.options().copyDefaults(true);
        for (String section : _file.getKeys(false))
        {
            readSection(section, _file.getConfigurationSection(section));
        }
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the items
     * @throws IllegalStateException if an item is not valid
     */
    public static ItemFile load(Path _folder, ClassLoader _resources)
    {
        return new ItemFile(ConfigurationFile.load(_folder, NAME, _resources));
    }

    /**
     * Get the category of every item.
     *
     * @return the categories, by identifier
     */
    public Map<String, ItemCategory> categories()
    {
        return Map.copyOf(m_categories);
    }

    /**
     * Get the items that Fireland defines itself.
     *
     * @return the definitions, by identifier
     */
    public Map<String, CustomItem> customItems()
    {
        return Map.copyOf(m_customItems);
    }

    /**
     * Get the items that WeaponMechanics defines.
     *
     * @return their names in WeaponMechanics, by identifier
     */
    public Map<String, MechanicsItem> mechanicsItems()
    {
        return Map.copyOf(m_mechanicsItems);
    }

    private void readSection(String _name, ConfigurationSection _section)
    {
        MechanicsKind kind = MECHANICS_ITEMS.get(_name);
        if (_section == null || kind == null && !CUSTOM_ITEMS.equals(_name))
        {
            throw new IllegalStateException(NAME + ": " + _name + " is not a known list of items");
        }
        if (kind == null)
        {
            readItems(_section, CUSTOM_KEYS, m_customItems, ItemFile::readCustomItem);
        }
        else
        {
            readItems(_section, MECHANICS_KEYS, m_mechanicsItems, (id, values) -> readMechanicsItem(id, kind, values));
        }
    }

    private <T> void readItems(ConfigurationSection _section, Set<String> _keys, Map<String, T> _items,
            BiFunction<String, ConfigurationSection, T> _reader)
    {
        for (String id : _section.getKeys(false))
        {
            ConfigurationSection values = _section.getConfigurationSection(id);
            check(values != null && IDENTIFIER.matcher(id).matches(), id, "is not a valid item");
            values.getKeys(false).forEach(key -> check(_keys.contains(key), id, "has an unknown value, " + key));
            ItemCategory category = readEnum(ItemCategory.class, id, values, "category");
            check(m_categories.putIfAbsent(id, category) == null, id, "is written twice");
            _items.put(id, _reader.apply(id, values));
        }
    }

    private MechanicsItem readMechanicsItem(String _id, MechanicsKind _kind, ConfigurationSection _values)
    {
        MechanicsItem item = new MechanicsItem(_kind, readText(_id, _values, "title"));
        check(!m_mechanicsItems.containsValue(item), _id, "has the title of another item");
        return item;
    }

    private static CustomItem readCustomItem(String _id, ConfigurationSection _values)
    {
        Material material = readEnum(Material.class, _id, _values, "material");
        check(material.isItem() && !material.isAir(), _id, "has a material that is not an item");
        int stack = readNumber(_id, _values, "stack", material.getMaxStackSize());
        check(stack >= 1 && stack <= LARGEST_STACK, _id, "must have a stack between 1 and " + LARGEST_STACK);
        check(stack == 1 || material.getMaxDurability() == 0, _id, "can be damaged, so it cannot have a stack");
        int model = readNumber(_id, _values, "model", 0);
        check(model >= 0, _id, "has a negative model");
        List<Component> lore = _values.getStringList("lore").stream()
                .map(MiniMessage.miniMessage()::deserialize)
                .toList();
        return new CustomItem(material, model, stack, readName(_id, _values), lore);
    }

    /**
     * Read a name as a text that the resource pack can translate. Every player then sees the same item in their own
     * language, and two units always stack. Without the resource pack, the name of the file is shown.
     *
     * @param _id     the identifier, which is also the end of the translation key
     * @param _values the values of the item
     * @return the name
     */
    private static Component readName(String _id, ConfigurationSection _values)
    {
        Component name = MiniMessage.miniMessage().deserialize(readText(_id, _values, "name"));
        if (name instanceof TextComponent text && text.children().isEmpty())
        {
            return Component.translatable(TRANSLATION_PREFIX + _id, text.content()).style(text.style());
        }
        throw invalid(_id, "has a name with more than one color");
    }

    private static String readText(String _id, ConfigurationSection _values, String _key)
    {
        String text = _values.getString(_key);
        check(text != null && !text.isBlank(), _id, "has no " + _key);
        return text;
    }

    private static int readNumber(String _id, ConfigurationSection _values, String _key, int _default)
    {
        if (!_values.contains(_key))
        {
            return _default;
        }
        check(_values.isInt(_key), _id, "has a " + _key + " that is not a number");
        return _values.getInt(_key);
    }

    private static <E extends Enum<E>> E readEnum(Class<E> _type, String _id, ConfigurationSection _values, String _key)
    {
        String name = readText(_id, _values, _key);
        return Arrays.stream(_type.getEnumConstants())
                .filter(constant -> constant.name().equals(name.toUpperCase(Locale.ROOT)))
                .findFirst()
                .orElseThrow(() -> invalid(_id, "has an unknown " + _key + ", " + name));
    }

    private static void check(boolean _valid, String _id, String _problem)
    {
        if (!_valid)
        {
            throw invalid(_id, _problem);
        }
    }

    private static IllegalStateException invalid(String _id, String _problem)
    {
        return new IllegalStateException(NAME + ": the item " + _id + " " + _problem);
    }
}
