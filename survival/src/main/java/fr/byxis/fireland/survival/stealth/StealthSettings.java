package fr.byxis.fireland.survival.stealth;

import java.time.Duration;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.inventory.EquipmentSlot;

/**
 * The values of {@code stealth.yml}.
 *
 * @param costs             what each situation takes from the score
 * @param sneaking          what sneaking gives back to a player who moves
 * @param camouflage        what hides
 * @param noticeFactor      multiplied by the square of the missing score, the distance at which a monster notices a player
 * @param sight             what a monster sees, whatever the score
 * @param otherMonsters     the monsters that are not hostile in vanilla
 * @param shot              what a shot does
 * @param revealingMaterial the material that cancels the stealth of the player who carries it
 */
public record StealthSettings(Costs costs, double sneaking, Camouflage camouflage, double noticeFactor, Sight sight,
                              Set<EntityType> otherMonsters, Shot shot,
                              Material revealingMaterial)
{
    private static final Duration MOVE = Duration.ofMillis(500);
    private static final Duration MEAL = Duration.ofMillis(1500);

    /**
     * Copy the set.
     */
    public StealthSettings
    {
        otherMonsters = Set.copyOf(otherMonsters);
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     * @throws IllegalArgumentException if a monster, a season or the revealing material does not exist
     */
    public static StealthSettings from(ConfigurationSection _file)
    {
        return new StealthSettings(
                new Costs(_file.getDouble("costs.moving"), _file.getDouble("costs.running"), _file.getDouble("costs.in-air"),
                        _file.getDouble("costs.eating"), _file.getDouble("costs.lamp")),
                _file.getDouble("sneaking"),
                new Camouflage(itemsBySeason(_file.getConfigurationSection("camouflage.suits")),
                        Map.of(EquipmentSlot.HEAD, _file.getDouble("camouflage.helmet"),
                                EquipmentSlot.CHEST, _file.getDouble("camouflage.chestplate"),
                                EquipmentSlot.LEGS, _file.getDouble("camouflage.leggings"),
                                EquipmentSlot.FEET, _file.getDouble("camouflage.boots")),
                        _file.getDouble("camouflage.incomplete-set")),
                _file.getDouble("notice-factor"),
                new Sight(_file.getDouble("sight.distance"), _file.getDouble("sight.sneaking-distance"),
                        _file.getDouble("sight.angle"), _file.getDouble("sight.close-distance"),
                        _file.getDouble("sight.sneaking-close-distance")),
                _file.getStringList("other-monsters").stream().map(EntityType::valueOf).collect(Collectors.toSet()),
                new Shot(Duration.ofSeconds(_file.getLong("shot.noticed-seconds")), _file.getDouble("shot.noise"),
                        _file.getDouble("shot.silenced-noise"), Set.copyOf(_file.getStringList("shot.silencers"))),
                Material.valueOf(_file.getString("revealing-material")));
    }

    private static Map<Season, Set<String>> itemsBySeason(ConfigurationSection _suits)
    {
        Map<Season, Set<String>> items = new EnumMap<>(Season.class);
        for (String suit : _suits.getKeys(false))
        {
            for (String season : _suits.getStringList(suit + ".seasons"))
            {
                items.computeIfAbsent(Season.of(season), key -> new HashSet<>())
                        .addAll(_suits.getStringList(suit + ".items"));
            }
        }
        return items;
    }

    /**
     * Tell how long each action keeps a player visible.
     *
     * @return the duration of each trace
     */
    public Map<Trace, Duration> traceDurations()
    {
        return Map.of(Trace.MOVE, MOVE, Trace.MEAL, MEAL, Trace.SHOT, shot.noticed());
    }

    /**
     * What each situation takes from the score.
     *
     * @param moving  changing place
     * @param running sprinting, swimming or climbing
     * @param inAir   being off the ground
     * @param eating  having just eaten or drunk
     * @param lamp    holding a lamp that is on
     */
    public record Costs(double moving, double running, double inAir, double eating, double lamp)
    {
    }

    /**
     * What hides a player.
     *
     * @param items         the identifiers of the pieces that hide in each season, in the catalog of the items
     * @param values        what each place gives back when the four pieces are worn and in season
     * @param incompleteSet the part of the values that remains when a piece is missing or out of season, between 0 and 1
     */
    public record Camouflage(Map<Season, Set<String>> items, Map<EquipmentSlot, Double> values, double incompleteSet)
    {
        /**
         * Copy the collections.
         */
        public Camouflage
        {
            items = Map.copyOf(items);
            values = Map.copyOf(values);
        }

        /**
         * Tell if an item hides a player.
         *
         * @param _item   the identifier of the item
         * @param _season the current season
         * @return false if it is not camouflage, or out of season
         */
        public boolean hides(String _item, Season _season)
        {
            return items.getOrDefault(_season, Set.of()).contains(_item);
        }
    }

    /**
     * What a monster sees, when nothing is between it and the player.
     *
     * @param distance              how far it sees a player in front of it, in blocks
     * @param sneakingDistance      how far it sees a player who sneaks in front of it, in blocks
     * @param angle                 the width of its field of view, in degrees
     * @param closeDistance         how close it notices a player from every side, in blocks
     * @param sneakingCloseDistance how close it notices a player who sneaks from every side, in blocks
     */
    public record Sight(double distance, double sneakingDistance, double angle, double closeDistance,
                        double sneakingCloseDistance)
    {
    }

    /**
     * What a shot does.
     *
     * @param noticed       how long every monster notices the shooter
     * @param noise         how far a shot is heard, in blocks
     * @param silencedNoise how far a shot with a silencer is heard, in blocks
     * @param silencers     the titles in WeaponMechanics of the silencers, and of the weapons that are silent without one
     */
    public record Shot(Duration noticed, double noise, double silencedNoise, Set<String> silencers)
    {
        /**
         * Copy the set.
         */
        public Shot
        {
            silencers = Set.copyOf(silencers);
        }
    }
}
