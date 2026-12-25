package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.LootLink;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The folder {@code map} of the plugin. A file is written under another name, then renamed, so a crash leaves it complete or
 * absent.
 */
public class ZoneFiles
{
    private static final String YAML = ".yml";
    private static final String MIN_X = "min-x";
    private static final String MIN_Z = "min-z";
    private static final String MAX_X = "max-x";
    private static final String MAX_Z = "max-z";
    private static final String STATE = "state";
    private static final String AUTHOR = "author";
    private static final String REASON = "reason";

    private final Path m_zones;
    private final Path m_approved;

    /**
     * Create the access, and the folders if they are missing.
     *
     * @param _folder the folder {@code map}
     */
    public ZoneFiles(Path _folder)
    {
        this.m_zones = _folder.resolve("zones");
        this.m_approved = _folder.resolve("approved");
        try
        {
            Files.createDirectories(m_zones);
            Files.createDirectories(m_approved);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("The folder of the zones cannot be created", e);
        }
    }

    /**
     * Read every zone.
     *
     * @return the zones
     * @throws IllegalStateException if a file has a mistake
     */
    public List<MapZone> readAll()
    {
        try (Stream<Path> files = Files.list(m_zones))
        {
            return files.filter(file -> file.toString().endsWith(YAML)).map(ZoneFiles::read).toList();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("The zones cannot be read", e);
        }
    }

    private static MapZone read(Path _file)
    {
        YamlConfiguration values = new YamlConfiguration();
        try
        {
            values.loadFromString(Files.readString(_file));
            Area area = new Area(number(values, MIN_X), number(values, MIN_Z), number(values, MAX_X), number(values, MAX_Z));
            String name = _file.getFileName().toString();
            return new MapZone(name.substring(0, name.length() - YAML.length()), area,
                    ZoneState.valueOf(values.getString(STATE, "")), values.getString(AUTHOR, ""), values.getString(REASON, ""));
        }
        catch (IOException | InvalidConfigurationException | IllegalArgumentException e)
        {
            throw new IllegalStateException("The zone of " + _file + " cannot be read", e);
        }
    }

    private static int number(YamlConfiguration _values, String _key)
    {
        if (!_values.isInt(_key))
        {
            throw new IllegalArgumentException(_key + " must be a whole number");
        }
        return _values.getInt(_key);
    }

    /**
     * Write a zone, and replace the file it had.
     *
     * @param _zone the zone
     */
    public void write(MapZone _zone)
    {
        YamlConfiguration values = new YamlConfiguration();
        values.set(MIN_X, _zone.area().minX());
        values.set(MIN_Z, _zone.area().minZ());
        values.set(MAX_X, _zone.area().maxX());
        values.set(MAX_Z, _zone.area().maxZ());
        values.set(STATE, _zone.state().name());
        values.set(AUTHOR, _zone.author());
        values.set(REASON, _zone.reason());
        replace(m_zones.resolve(_zone.name() + YAML), file -> Files.writeString(file, values.saveToString()));
    }

    /**
     * Delete a zone with its approval. The approval goes first, so a crash never leaves one that belongs to no zone.
     *
     * @param _name the name of the zone
     */
    public void delete(String _name)
    {
        removeApproved(_name);
        delete(m_zones.resolve(_name + YAML));
    }

    private static void delete(Path _file)
    {
        try
        {
            Files.deleteIfExists(_file);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(_file + " cannot be deleted", e);
        }
    }

    /**
     * Get the file of an approved zone.
     *
     * @param _name the name of the zone
     * @return the file, which may not exist
     */
    public Path approved(String _name)
    {
        return m_approved.resolve(_name + ".schem");
    }

    /**
     * Write the file of an approved zone, and replace the one of an older approval.
     *
     * @param _name   the name of the zone
     * @param _loot   the links of its chests, written first because they mean nothing without the blocks
     * @param _writer writes the content
     */
    public void approve(String _name, Set<LootLink> _loot, FileWriter _writer)
    {
        LootCopy.write(approved(_name), _loot);
        replace(approved(_name), _writer);
    }

    /**
     * Forget the approval of a zone.
     *
     * @param _name the name of the zone
     */
    public void removeApproved(String _name)
    {
        delete(approved(_name));
        delete(LootCopy.fileOf(approved(_name)));
    }

    /**
     * Write a file under another name, then rename it.
     *
     * @param _file   the file, which can already exist
     * @param _writer writes the content
     */
    static void replace(Path _file, FileWriter _writer)
    {
        Path draft = _file.resolveSibling(_file.getFileName() + ".tmp");
        try
        {
            _writer.write(draft);
            Files.move(draft, _file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(_file + " cannot be written", e);
        }
    }

    /**
     * Writes the content of a file.
     */
    @FunctionalInterface
    public interface FileWriter
    {
        /**
         * Write the content.
         *
         * @param _file where to write it
         * @throws IOException if the disk refuses
         */
        void write(Path _file) throws IOException;
    }
}
