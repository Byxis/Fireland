package fr.byxis.fireland.core.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Read the YAML files that the plugin ships and that the administrators can edit.
 */
public final class ConfigurationFile
{
    private ConfigurationFile()
    {
    }

    /**
     * Load a file from the folder of the plugin, and create it if it does not exist.
     * A value missing from the file, for example after an update, keeps the one shipped with the plugin.
     *
     * @param _folder    the folder of the plugin
     * @param _name      the name of the file
     * @param _resources the class loader that holds the shipped file
     * @return the values of the file
     */
    public static YamlConfiguration load(Path _folder, String _name, ClassLoader _resources)
    {
        Path file = _folder.resolve(_name);
        try (InputStream stream = _resources.getResourceAsStream(_name))
        {
            if (stream == null)
            {
                throw new IllegalStateException("The plugin does not contain " + _name);
            }
            byte[] shipped = stream.readAllBytes();
            if (Files.notExists(file))
            {
                Files.createDirectories(_folder);
                Files.write(file, shipped);
            }
            YamlConfiguration values = parse(Files.readString(file), _name);
            values.setDefaults(parse(new String(shipped, StandardCharsets.UTF_8), _name));
            return values;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not read " + _name, e);
        }
    }

    private static YamlConfiguration parse(String _content, String _name)
    {
        YamlConfiguration values = new YamlConfiguration();
        try
        {
            values.loadFromString(_content);
        }
        catch (InvalidConfigurationException e)
        {
            throw new IllegalStateException(_name + " is not valid YAML", e);
        }
        return values;
    }
}
