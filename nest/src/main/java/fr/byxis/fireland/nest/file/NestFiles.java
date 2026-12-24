package fr.byxis.fireland.nest.file;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * The folder that holds one file for each nest.
 */
public class NestFiles
{
    static final String EXTENSION = ".yml";
    private static final Pattern ID = Pattern.compile("[a-z0-9-]+");

    private final Path m_folder;
    private final NestReader m_reader;

    /**
     * Create the access to the files.
     *
     * @param _folder the folder, which must exist
     * @param _reader reads the content of a file
     */
    public NestFiles(Path _folder, NestReader _reader)
    {
        this.m_folder = _folder;
        this.m_reader = _reader;
    }

    /**
     * Read every nest. A wrong file gives its mistakes, and does not stop the others.
     *
     * @return the result of each file, by the identifier of its nest
     */
    public SortedMap<String, NestReading> readAll()
    {
        SortedMap<String, NestReading> readings = new TreeMap<>();
        try (Stream<Path> files = Files.list(m_folder))
        {
            files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(EXTENSION))
                    .map(name -> name.substring(0, name.length() - EXTENSION.length()))
                    .forEach(id -> readings.put(id, read(id)));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not list the nests in " + m_folder, e);
        }
        return readings;
    }

    /**
     * Read one nest again.
     *
     * @param _id its identifier
     * @return the nest or its mistakes
     */
    public NestReading read(String _id)
    {
        if (!isValidId(_id))
        {
            return NestReading.unreadable(_id, "the name of the file can only have small letters without accents, numbers "
                    + "and dashes");
        }
        try
        {
            YamlConfiguration values = new YamlConfiguration();
            values.loadFromString(Files.readString(m_folder.resolve(_id + EXTENSION)));
            return m_reader.read(_id, values);
        }
        catch (InvalidConfigurationException e)
        {
            return NestReading.unreadable(_id, "the file is not valid YAML: " + e.getMessage());
        }
        catch (IOException e)
        {
            return NestReading.unreadable(_id, "the file cannot be read: " + e);
        }
    }

    static boolean isValidId(String _id)
    {
        return ID.matcher(_id).matches();
    }
}
