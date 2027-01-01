package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.world.envoy.EnvoyKind;
import fr.byxis.fireland.world.envoy.EnvoyLoot;
import fr.byxis.fireland.world.stash.Find;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * The values of {@code envoy.yml}.
 *
 * @param time          when the drop of the evening appears, in the time of Paris
 * @param announcements how long before that time the players are told
 * @param lifetime      how long a drop stays
 * @param level         the level that a player needs to open a drop
 * @param block         the block of the crate
 * @param loot          what each kind of drop holds and gives
 */
public record EnvoySettings(LocalTime time, List<Duration> announcements, Duration lifetime, int level, Material block,
                            Map<EnvoyKind, EnvoyLoot> loot)
{
    /** The name of the file. */
    public static final String FILE = "envoy.yml";

    private static final String TIME = "time";
    private static final String ANNOUNCEMENTS = "announcements-seconds-before";
    private static final String LIFETIME = "minutes";
    private static final String LEVEL = "level";
    private static final String BLOCK = "block";
    private static final String DAILY = "daily";
    private static final String SATURDAY = "saturday";
    private static final String AMMO = "ammo";
    private static final String COMMANDS = "commands";
    private static final String LOTS = "lots";
    private static final String FINDS = "finds";
    private static final String RARE_CHANCE = "rare-chance";
    private static final String RARE = "rare";
    private static final String CHANCE = "chance";
    private static final String ITEMS = "items";
    private static final int MOST_LOTS = 27;
    private static final int LARGEST_AMOUNT = 64;
    private static final int PERCENT = 100;
    private static final int LONGEST_MINUTES = 180;
    private static final int EARLIEST_ANNOUNCEMENT = 3600;

    /**
     * Copy the collections.
     */
    public EnvoySettings
    {
        announcements = List.copyOf(announcements);
        loot = Map.copyOf(loot);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @param _isItem    tells if the catalog has an item
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static EnvoySettings load(Path _folder, ClassLoader _resources, Predicate<String> _isItem)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(TIME, ANNOUNCEMENTS, LIFETIME, LEVEL, BLOCK, DAILY, AMMO, SATURDAY);
        List<Integer> seconds = file.numbers(ANNOUNCEMENTS);
        file.check(seconds.stream().allMatch(value -> value > 0 && value <= EARLIEST_ANNOUNCEMENT), ANNOUNCEMENTS,
                "must be between 1 and " + EARLIEST_ANNOUNCEMENT);
        return new EnvoySettings(readTime(file), seconds.stream().map(Duration::ofSeconds).toList(),
                Duration.ofMinutes(file.number(LIFETIME, 1, LONGEST_MINUTES)), file.number(LEVEL, 0), readBlock(file),
                Map.of(EnvoyKind.DAILY, readLoot(file.section(DAILY), _isItem),
                        EnvoyKind.AMMO, readLoot(file.section(AMMO), _isItem),
                        EnvoyKind.SATURDAY, readLoot(file.section(SATURDAY), _isItem)));
    }

    private static LocalTime readTime(FileSection _file)
    {
        String text = _file.requiredText(TIME);
        try
        {
            return LocalTime.parse(text);
        }
        catch (DateTimeParseException error)
        {
            IllegalStateException mistake = _file.error(TIME, "must be a time such as 20:00, not " + text);
            mistake.initCause(error);
            throw mistake;
        }
    }

    private static Material readBlock(FileSection _file)
    {
        String name = _file.requiredText(BLOCK);
        Material block = Material.matchMaterial(name);
        _file.check(block != null && block.isBlock() && !block.isAir(), BLOCK, "is not a block: " + name);
        return block;
    }

    private static EnvoyLoot readLoot(FileSection _section, Predicate<String> _isItem)
    {
        _section.allowOnly(COMMANDS, LOTS, FINDS, RARE_CHANCE, RARE);
        return new EnvoyLoot(_section.texts(COMMANDS), _section.number(LOTS, 1, MOST_LOTS),
                readFinds(_section, FINDS, _isItem), _section.number(RARE_CHANCE, 0, PERCENT),
                readFinds(_section, RARE, _isItem));
    }

    private static List<Find> readFinds(FileSection _file, String _key, Predicate<String> _isItem)
    {
        FileSection section = _file.section(_key);
        List<Find> finds = section.keys().stream().map(name -> readFind(name, section.section(name), _isItem)).toList();
        _file.check(finds.stream().mapToInt(Find::chance).sum() == PERCENT, _key, "must have chances whose total is 100");
        return finds;
    }

    private static Find readFind(String _name, FileSection _section, Predicate<String> _isItem)
    {
        _section.allowOnly(CHANCE, ITEMS);
        FileSection values = _section.section(ITEMS);
        Map<String, Integer> items = new HashMap<>();
        for (String id : values.keys())
        {
            values.check(_isItem.test(id), id, "is not in items.yml");
            items.put(id, values.number(id, 1, LARGEST_AMOUNT));
        }
        _section.check(!items.isEmpty(), ITEMS, "is empty");
        return new Find(_name, _section.number(CHANCE, 1, PERCENT), items);
    }
}
