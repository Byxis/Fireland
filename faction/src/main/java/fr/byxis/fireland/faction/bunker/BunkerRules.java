package fr.byxis.fireland.faction.bunker;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.faction.FactionLevel;
import fr.byxis.fireland.faction.FactionRules;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * The levels, the production and the looks of the bunkers, read from {@code bunkers.yml}.
 */
public final class BunkerRules
{
    private static final String NAME = "bunkers.yml";
    private static final String WORLD = "world";
    private static final String SKIN_DAYS = "skin-days";
    private static final String LEVELS = "levels";
    private static final String FACTION_LEVEL = "faction-level";
    private static final String CHESTS = "chests";
    private static final String TOKENS = "tokens";
    private static final String PRODUCTION = "production";
    private static final String MACHINE = "machine";
    private static final String DAYS = "days";
    private static final String QUANTITIES = "quantities";
    private static final String SKINS = "skins";
    private static final String ICON = "icon";
    private static final int MOST_CHESTS = 25;

    private final String m_world;
    private final Duration m_skinDelay;
    private final List<BunkerLevel> m_levels;
    private final List<Product> m_products;
    private final Map<String, BunkerSkin> m_skins;

    private BunkerRules(FileSection _file, FactionRules _factions, Predicate<String> _isItem)
    {
        _file.allowOnly(WORLD, SKIN_DAYS, LEVELS, PRODUCTION, SKINS);
        this.m_world = _file.requiredText(WORLD);
        this.m_skinDelay = Duration.ofDays(_file.number(SKIN_DAYS, 0));
        this.m_levels = readLevels(_file.section(LEVELS), _factions);
        _file.check(!m_levels.isEmpty(), LEVELS, "must have a level");
        this.m_products = readProducts(_file.section(PRODUCTION), m_levels.size(), _isItem);
        this.m_skins = readSkins(_file.section(SKINS));
        _file.check(m_skins.containsKey(BunkerSkin.DEFAULT), SKINS, "must have the skin " + BunkerSkin.DEFAULT);
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @param _factions  what the levels of a faction allow
     * @param _isItem    tells whether an item exists
     * @return the rules
     * @throws IllegalStateException if a value is not valid
     */
    public static BunkerRules load(Path _folder, ClassLoader _resources, FactionRules _factions,
            Predicate<String> _isItem)
    {
        return new BunkerRules(FileSection.loadAsWritten(_folder, NAME, _resources), _factions, _isItem);
    }

    /**
     * Get the world of the bunkers.
     *
     * @return the name of the world
     */
    public String world()
    {
        return m_world;
    }

    /**
     * Get how long a look must be kept.
     *
     * @return the time between two changes
     */
    public Duration skinDelay()
    {
        return m_skinDelay;
    }

    /**
     * Get what the level of a bunker allows.
     *
     * @param _bunker the bunker
     * @return its level, or the last one if the file has fewer levels now
     */
    public BunkerLevel levelOf(Bunker _bunker)
    {
        return m_levels.get(Math.min(_bunker.level(), m_levels.size()) - 1);
    }

    /**
     * Get what the next level of a bunker asks.
     *
     * @param _bunker the bunker
     * @return the next level, or empty at the last one
     */
    public Optional<BunkerLevel> nextLevelOf(Bunker _bunker)
    {
        return _bunker.level() < m_levels.size() ? Optional.of(m_levels.get(_bunker.level())) : Optional.empty();
    }

    /**
     * Get the last level.
     *
     * @return the level that opens every chest
     */
    public BunkerLevel lastLevel()
    {
        return m_levels.getLast();
    }

    /**
     * Get the level that opens a chest.
     *
     * @param _chest the number of the chest, from 1 to the chests of the last level
     * @return the number of the level
     */
    public int levelOfChest(int _chest)
    {
        return m_levels.stream().filter(level -> level.chests() >= _chest).findFirst().orElseThrow().number();
    }

    /**
     * Get the level that a faction needs to have a bunker.
     *
     * @return the level of the faction
     */
    public int factionLevel()
    {
        return m_levels.getFirst().factionLevel();
    }

    /**
     * Get everything that the bunkers make.
     *
     * @return the products, in the order of the file
     */
    public List<Product> products()
    {
        return m_products;
    }

    /**
     * Get what one machine makes.
     *
     * @param _machine the machine
     * @return its products, in the order of the file
     */
    public List<Product> productsOf(Machine _machine)
    {
        return m_products.stream().filter(product -> product.machine() == _machine).toList();
    }

    /**
     * Get every look.
     *
     * @return the looks, in the order of the file
     */
    public Collection<BunkerSkin> skins()
    {
        return m_skins.values();
    }

    private static List<BunkerLevel> readLevels(FileSection _levels, FactionRules _factions)
    {
        List<BunkerLevel> levels = new ArrayList<>();
        int factionLevel = 0;
        int chests = 0;
        for (int number : _levels.numberedKeys(1, Short.MAX_VALUE))
        {
            String key = String.valueOf(number);
            _levels.check(number == levels.size() + 1, key, "must follow the previous level");
            FileSection values = _levels.section(key);
            values.allowOnly(FACTION_LEVEL, CHESTS, TOKENS);
            factionLevel = values.number(FACTION_LEVEL, factionLevel);
            chests = values.number(CHESTS, chests, MOST_CHESTS);
            Optional<FactionLevel> faction = _factions.level(factionLevel);
            values.check(faction.isPresent(), FACTION_LEVEL, "is not a level of factions.yml");
            levels.add(new BunkerLevel(number, factionLevel, faction.orElseThrow().money(),
                    values.optionalNumber(TOKENS), chests));
        }
        return Collections.unmodifiableList(levels);
    }

    private static List<Product> readProducts(FileSection _production, int _lastLevel, Predicate<String> _isItem)
    {
        List<Product> products = new ArrayList<>();
        for (String item : _production.keys())
        {
            _production.check(_isItem.test(item), item, "is not an item");
            FileSection values = _production.section(item);
            values.allowOnly(MACHINE, DAYS, QUANTITIES);
            Optional<Machine> machine = Machine.find(values.requiredText(MACHINE));
            values.check(machine.isPresent(), MACHINE, "is not a machine");
            FileSection levels = values.section(QUANTITIES);
            NavigableMap<Integer, Integer> quantities = new TreeMap<>();
            int previous = 0;
            for (int level : levels.numberedKeys(1, _lastLevel))
            {
                previous = levels.number(String.valueOf(level), previous + 1, Short.MAX_VALUE);
                quantities.put(level, previous);
            }
            products.add(new Product(item, machine.orElseThrow(), values.number(DAYS, 1, Short.MAX_VALUE), quantities));
        }
        return Collections.unmodifiableList(products);
    }

    private static Map<String, BunkerSkin> readSkins(FileSection _skins)
    {
        Map<String, BunkerSkin> skins = new LinkedHashMap<>();
        for (String id : _skins.keys())
        {
            FileSection values = _skins.section(id);
            values.allowOnly(ICON, Language.FRENCH.code(), Language.ENGLISH.code());
            Material icon = Material.matchMaterial(values.requiredText(ICON));
            values.check(icon != null && icon.isItem(), ICON, "is not an item of the game");
            Map<Language, String> names = new EnumMap<>(Language.class);
            for (Language language : Language.values())
            {
                names.put(language, values.requiredText(language.code()));
            }
            skins.put(id, new BunkerSkin(id, icon, names));
        }
        return Collections.unmodifiableMap(skins);
    }
}
