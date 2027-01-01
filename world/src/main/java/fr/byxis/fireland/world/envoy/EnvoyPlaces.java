package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The places where a drop can appear, kept in {@code envoy-places.yml}. The commands of the staff write the file at once.
 */
public class EnvoyPlaces
{
    /** The name of the file. */
    public static final String FILE = "envoy-places.yml";

    private static final String KEY = "places";
    private static final int PARTS = 4;

    private final Path m_file;
    private final List<BlockPlace> m_places = new ArrayList<>();

    private EnvoyPlaces(Path _file)
    {
        this.m_file = _file;
    }

    /**
     * Read the file. A missing file means that there is no place yet.
     *
     * @param _folder the folder of the plugin
     * @return the places
     * @throws IllegalStateException if the file cannot be read or has a mistake
     */
    public static EnvoyPlaces load(Path _folder)
    {
        EnvoyPlaces places = new EnvoyPlaces(_folder.resolve(FILE));
        if (Files.exists(places.m_file))
        {
            places.read();
        }
        return places;
    }

    List<BlockPlace> all()
    {
        return List.copyOf(m_places);
    }

    boolean add(BlockPlace _place)
    {
        if (m_places.contains(_place))
        {
            return false;
        }
        m_places.add(_place);
        write();
        return true;
    }

    Optional<BlockPlace> removeNearest(BlockPlace _from)
    {
        Optional<BlockPlace> nearest = m_places.stream().filter(place -> place.world().equals(_from.world()))
                .min(Comparator.comparingDouble(place -> Math.hypot(place.x() - _from.x(), place.z() - _from.z())));
        nearest.ifPresent(place ->
        {
            m_places.remove(place);
            write();
        });
        return nearest;
    }

    private void read()
    {
        YamlConfiguration values = new YamlConfiguration();
        try
        {
            values.load(m_file.toFile());
        }
        catch (IOException | InvalidConfigurationException error)
        {
            throw new IllegalStateException(FILE + " cannot be read", error);
        }
        values.getStringList(KEY).forEach(line -> m_places.add(parse(line)));
    }

    private static BlockPlace parse(String _line)
    {
        String[] parts = _line.strip().split("\\s+");
        if (parts.length != PARTS)
        {
            throw new IllegalStateException(FILE + ": \"" + _line + "\" must be a world, x, y and z");
        }
        try
        {
            return new BlockPlace(parts[0], Integer.parseInt(parts[1]), Integer.parseInt(parts[2]),
                    Integer.parseInt(parts[3]));
        }
        catch (NumberFormatException error)
        {
            throw new IllegalStateException(FILE + ": \"" + _line + "\" has a wrong number", error);
        }
    }

    private void write()
    {
        YamlConfiguration values = new YamlConfiguration();
        values.set(KEY, m_places.stream()
                .map(place -> String.join(" ", place.world(), String.valueOf(place.x()), String.valueOf(place.y()),
                        String.valueOf(place.z())))
                .toList());
        try
        {
            values.save(m_file.toFile());
        }
        catch (IOException error)
        {
            throw new IllegalStateException(FILE + " cannot be written", error);
        }
    }
}
