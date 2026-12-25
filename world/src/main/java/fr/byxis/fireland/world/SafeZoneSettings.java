package fr.byxis.fireland.world;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.world.respawn.Arrival;
import fr.byxis.fireland.world.respawn.Side;
import fr.byxis.fireland.world.safezone.SafeZones;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * The values of {@code safe-zones.yml}.
 *
 * @param worlds     the names of the worlds where leaving a safe zone protects
 * @param protection how long this protection lasts
 * @param arrivals   where a player comes back to life, by the name of the region of each safe zone
 * @param bases      where the players of each side come back to life without a safe zone
 * @param firstJoin  where a new player arrives
 */
public record SafeZoneSettings(Set<String> worlds, Duration protection, Map<String, Arrival> arrivals,
                               Map<Side, Place> bases, Place firstJoin)
{
    /** The name of the file. */
    public static final String FILE = "safe-zones.yml";

    private static final String WORLDS = "worlds";
    private static final String LENGTH = "protection-seconds";
    private static final String ZONES = "zones";
    private static final String BASES = "bases";
    private static final String FIRST_JOIN = "first-join";
    private static final String NATION = "nation";
    private static final String ARRIVAL = "arrival";

    /**
     * Copy the collections.
     */
    public SafeZoneSettings
    {
        worlds = Set.copyOf(worlds);
        arrivals = Map.copyOf(arrivals);
        bases = Map.copyOf(bases);
    }

    /**
     * Read the file, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the settings
     * @throws IllegalStateException if a value is wrong
     */
    public static SafeZoneSettings load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.loadAsWritten(_folder, FILE, _resources);
        file.allowOnly(WORLDS, LENGTH, ZONES, BASES, FIRST_JOIN);
        return new SafeZoneSettings(Set.copyOf(file.texts(WORLDS)), Duration.ofSeconds(file.number(LENGTH, 1)),
                readArrivals(file.section(ZONES)), readBases(file.section(BASES)), Place.read(file.section(FIRST_JOIN)));
    }

    /**
     * Get every world named in the file.
     *
     * @return the names
     */
    public Set<String> allWorlds()
    {
        Set<String> names = new HashSet<>(worlds);
        arrivals.values().forEach(arrival -> names.add(arrival.place().world()));
        bases.values().forEach(place -> names.add(place.world()));
        names.add(firstJoin.world());
        return names;
    }

    private static Map<String, Arrival> readArrivals(FileSection _section)
    {
        Map<String, Arrival> arrivals = new HashMap<>();
        for (String zone : _section.keys())
        {
            boolean isValid = SafeZones.isSafeZone(zone) && zone.equals(zone.toLowerCase(Locale.ROOT));
            _section.check(isValid, zone, "must start with " + SafeZones.PREFIX + ", in lower case");
            FileSection values = _section.section(zone);
            values.allowOnly(NATION, ARRIVAL);
            arrivals.put(zone, new Arrival(readSide(values), Place.read(values.section(ARRIVAL))));
        }
        return arrivals;
    }

    private static Side readSide(FileSection _section)
    {
        String name = _section.text(NATION).orElse(nameOf(Side.NEUTRAL));
        Optional<Side> found = Arrays.stream(Side.values()).filter(side -> nameOf(side).equals(name)).findFirst();
        _section.check(found.isPresent(), NATION, "is " + name + ", which is not a nation");
        return found.orElseThrow();
    }

    private static Map<Side, Place> readBases(FileSection _section)
    {
        _section.allowOnly(Arrays.stream(Side.values()).map(SafeZoneSettings::nameOf).toArray(String[]::new));
        Map<Side, Place> bases = new EnumMap<>(Side.class);
        for (Side side : Side.values())
        {
            bases.put(side, Place.read(_section.section(nameOf(side))));
        }
        return bases;
    }

    private static String nameOf(Side _side)
    {
        return _side.name().toLowerCase(Locale.ROOT);
    }
}
