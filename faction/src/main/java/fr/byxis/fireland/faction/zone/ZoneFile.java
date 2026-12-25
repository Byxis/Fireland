package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.config.FileSection;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.config.ConfigurationFile;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The zones and their values, read from {@code zones.yml} and written there by the commands of the staff.
 */
public final class ZoneFile
{
    private static final String NAME = "zones.yml";
    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9-]{0,31}");
    private static final int LAST_HOUR = 24;
    private static final String SCHEDULE = "schedule";
    private static final String OPENS = "opens";
    private static final String CLOSES = "closes";
    private static final String PLAYER_LEVEL = "player-level";
    private static final String NEAR_BLOCKS = "near-blocks";
    private static final String TRAVEL = "travel";
    private static final String SECONDS = "seconds";
    private static final String COOLDOWN = "cooldown-minutes";
    private static final String NEW_ZONE = "new-zone";
    private static final String ZONES = "zones";
    private static final String CENTER = "center";
    private static final String ARRIVAL = "arrival";
    private static final String WORLD = "world";
    private static final List<String> VALUES = Arrays.stream(ZoneValue.values()).map(ZoneValue::id).toList();

    private final Path m_path;
    private final YamlConfiguration m_written;
    private final ZoneSettings m_settings;
    private final Map<ZoneValue, Integer> m_newZone;
    private final Map<String, Zone> m_zones = new TreeMap<>();

    private ZoneFile(Path _path, FileSection _file, YamlConfiguration _written)
    {
        this.m_path = _path;
        this.m_written = _written;
        _file.allowOnly(SCHEDULE, PLAYER_LEVEL, NEAR_BLOCKS, TRAVEL, NEW_ZONE, ZONES);
        this.m_settings = readSettings(_file);
        FileSection newZone = _file.section(NEW_ZONE);
        newZone.allowOnly(VALUES.toArray(String[]::new));
        this.m_newZone = readValues(newZone);
        FileSection zones = _file.section(ZONES);
        for (String id : zones.keys())
        {
            zones.check(isValidId(id), id, "must be made of small letters, digits and dashes");
            m_zones.put(id, readZone(id, zones.section(id)));
        }
    }

    /**
     * Read the file from the folder of the plugin, and create it if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _resources the class loader that holds the shipped file
     * @return the zones
     * @throws IllegalStateException if a value is not valid
     */
    public static ZoneFile load(Path _folder, ClassLoader _resources)
    {
        FileSection file = FileSection.load(_folder, NAME, _resources);
        return new ZoneFile(_folder.resolve(NAME), file, ConfigurationFile.load(_folder, NAME, _resources));
    }

    /**
     * Tell whether a zone can have a name.
     *
     * @param _id the name
     * @return true if it is made of small letters, digits and dashes
     */
    static boolean isValidId(String _id)
    {
        return ID.matcher(_id).matches();
    }

    /**
     * Get what is the same for every zone.
     *
     * @return the settings
     */
    ZoneSettings settings()
    {
        return m_settings;
    }

    /**
     * Get every zone.
     *
     * @return the zones, sorted by name
     */
    public Collection<Zone> all()
    {
        return List.copyOf(m_zones.values());
    }

    /**
     * Find a zone.
     *
     * @param _id its name in the file
     * @return the zone, or empty if there is none
     */
    public Optional<Zone> find(String _id)
    {
        return Optional.ofNullable(m_zones.get(_id));
    }

    /**
     * Add a zone with the values of a new one.
     *
     * @param _id     its name
     * @param _center the middle of its circle
     * @param _radius the size of its circle
     */
    void create(String _id, BlockPlace _center, int _radius)
    {
        put(new Zone(_id, _center, Optional.empty(), m_newZone).with(ZoneValue.RADIUS, _radius));
    }

    /**
     * Add a zone or change it, and write the file.
     *
     * @param _zone the zone
     */
    void put(Zone _zone)
    {
        String path = ZONES + "." + _zone.id();
        m_written.set(path, null);
        writePlace(path + "." + CENTER, _zone.center());
        _zone.arrival().ifPresent(arrival -> writePlace(path + "." + ARRIVAL, arrival));
        for (ZoneValue value : ZoneValue.values())
        {
            m_written.set(path + "." + value.id(), _zone.value(value));
        }
        write();
        m_zones.put(_zone.id(), _zone);
    }

    /**
     * Remove a zone, and write the file.
     *
     * @param _id its name
     */
    void remove(String _id)
    {
        m_written.set(ZONES + "." + _id, null);
        write();
        m_zones.remove(_id);
    }

    private void writePlace(String _path, BlockPlace _place)
    {
        m_written.set(_path + "." + WORLD, _place.world());
        m_written.set(_path + ".x", _place.x());
        m_written.set(_path + ".y", _place.y());
        m_written.set(_path + ".z", _place.z());
    }

    private void write()
    {
        try
        {
            m_written.save(m_path.toFile());
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not write " + m_path, e);
        }
    }

    private static ZoneSettings readSettings(FileSection _file)
    {
        FileSection schedule = _file.section(SCHEDULE);
        schedule.allowOnly(OPENS, CLOSES);
        int opens = schedule.number(OPENS, 0, LAST_HOUR - 1);
        FileSection travel = _file.section(TRAVEL);
        travel.allowOnly(SECONDS, COOLDOWN);
        return new ZoneSettings(new CaptureSchedule(opens, schedule.number(CLOSES, opens + 1, LAST_HOUR)),
                _file.number(PLAYER_LEVEL, 0), _file.number(NEAR_BLOCKS, 1, ZoneValue.MAXIMUM),
                travel.number(SECONDS, 0), Duration.ofMinutes(travel.number(COOLDOWN, 0)));
    }

    private static Zone readZone(String _id, FileSection _zone)
    {
        _zone.allowOnly(Stream.concat(VALUES.stream(), Stream.of(CENTER, ARRIVAL)).toArray(String[]::new));
        Optional<BlockPlace> arrival = _zone.keys().contains(ARRIVAL)
                ? Optional.of(readPlace(_zone.section(ARRIVAL)))
                : Optional.empty();
        return new Zone(_id, readPlace(_zone.section(CENTER)), arrival, readValues(_zone));
    }

    private static Map<ZoneValue, Integer> readValues(FileSection _section)
    {
        Map<ZoneValue, Integer> values = new EnumMap<>(ZoneValue.class);
        for (ZoneValue value : ZoneValue.values())
        {
            values.put(value, _section.number(value.id(), value.minimum(), ZoneValue.MAXIMUM));
        }
        return values;
    }

    private static BlockPlace readPlace(FileSection _place)
    {
        _place.allowOnly(WORLD, "x", "y", "z");
        return new BlockPlace(_place.requiredText(WORLD), _place.number("x", Integer.MIN_VALUE),
                _place.number("y", Integer.MIN_VALUE), _place.number("z", Integer.MIN_VALUE));
    }
}
