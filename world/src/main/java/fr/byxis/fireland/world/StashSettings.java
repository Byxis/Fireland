package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.world.stash.Find;
import fr.byxis.fireland.world.stash.StashArea;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.Material;

/**
 * The values of {@code stashes.yml}.
 *
 * @param areas          where the stashes appear, by the name of the world
 * @param distance       the smallest number of blocks between two stashes
 * @param playerDistance how far every player must be when a stash appears, in blocks
 * @param ground         the blocks where a stash can appear
 * @param shovel         the item that digs
 * @param uses           how many stashes a shovel digs before it breaks
 * @param seconds        how long the digging lasts
 * @param noise          how far the monsters hear a player who starts to dig, in blocks
 * @param oldAge         from when a stash hides something better
 * @param lifetime       from when a stash that nobody dug disappears
 * @param finds          what the stashes hide
 * @param oldFinds       what the old stashes hide
 */
public record StashSettings(Map<String, StashArea> areas, int distance, int playerDistance, Set<Material> ground,
                            String shovel, int uses, int seconds, double noise, Duration oldAge,
                            Duration lifetime, List<Find> finds, List<Find> oldFinds)
{
    /** The name of the file. */
    public static final String FILE = "stashes.yml";

    private static final String WORLDS = "worlds";
    private static final String DISTANCE = "distance";
    private static final String PLAYER_DISTANCE = "player-distance";
    private static final String GROUND = "ground";
    private static final String SHOVEL = "shovel";
    private static final String USES = "uses";
    private static final String SECONDS = "seconds";
    private static final String NOISE = "noise";
    private static final String OLD_AFTER = "old-after-days";
    private static final String LIFETIME = "disappears-after-days";
    private static final String FINDS = "finds";
    private static final String OLD_FINDS = "old-finds";
    private static final String COUNT = "count";
    private static final String RADIUS = "radius";
    private static final String CHANCE = "chance";
    private static final String ITEMS = "items";
    private static final int LARGEST_RADIUS = 1_000_000;
    private static final int LARGEST_AMOUNT = 64;
    private static final int PERCENT = 100;
    private static final double FARTHEST_NOISE = 200;

    /**
     * Copy the collections.
     */
    public StashSettings
    {
        areas = Map.copyOf(areas);
        ground = Set.copyOf(ground);
        finds = List.copyOf(finds);
        oldFinds = List.copyOf(oldFinds);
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
    public static StashSettings load(Path _folder, ClassLoader _resources, Predicate<String> _isItem)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(WORLDS, DISTANCE, PLAYER_DISTANCE, GROUND, SHOVEL, USES, SECONDS, NOISE, OLD_AFTER,
                LIFETIME, FINDS, OLD_FINDS);
        String shovel = file.requiredText(SHOVEL);
        checkItem(file, SHOVEL, shovel, _isItem);
        int oldAfter = file.number(OLD_AFTER, 1);
        int lifetime = file.number(LIFETIME, 1);
        file.check(lifetime > oldAfter, LIFETIME, "must be more than " + OLD_AFTER);
        return new StashSettings(readAreas(file.section(WORLDS)), file.number(DISTANCE, 0), file.number(PLAYER_DISTANCE, 0),
                BlockNames.read(file, GROUND), shovel, file.number(USES, 1), file.number(SECONDS, 1),
                file.decimal(NOISE, 0, FARTHEST_NOISE), Duration.ofDays(oldAfter), Duration.ofDays(lifetime),
                readFinds(file, FINDS, _isItem), readFinds(file, OLD_FINDS, _isItem));
    }

    private static Map<String, StashArea> readAreas(FileSection _section)
    {
        Map<String, StashArea> areas = new HashMap<>();
        for (String world : _section.keys())
        {
            FileSection values = _section.section(world);
            values.allowOnly(COUNT, RADIUS);
            areas.put(world, new StashArea(values.number(COUNT, 0), values.number(RADIUS, 1, LARGEST_RADIUS)));
        }
        return areas;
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
            checkItem(values, id, id, _isItem);
            items.put(id, values.number(id, 1, LARGEST_AMOUNT));
        }
        _section.check(!items.isEmpty(), ITEMS, "is empty");
        return new Find(_name, _section.number(CHANCE, 1, PERCENT), items);
    }

    private static void checkItem(FileSection _section, String _key, String _id, Predicate<String> _isItem)
    {
        _section.check(_isItem.test(_id), _key, "is " + _id + ", which is not in items.yml");
    }
}
