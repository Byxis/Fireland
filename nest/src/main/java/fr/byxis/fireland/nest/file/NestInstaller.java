package fr.byxis.fireland.nest.file;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * Creates the folder of the nests at the first start: the shipped files, with the values of the {@code essaim.yml} of
 * version 5 if the server has one. The old file is only read.
 */
public final class NestInstaller
{
    /** The nests that the plugin ships. */
    public static final List<String> SHIPPED = List.of("abysses", "antre-de-la-pondeuse", "bunker-de-latus",
            "centrale-nucleaire", "crypte", "entrepot-militaire", "hangar-silencieux", "immeuble-infeste", "laboratoire",
            "soute-du-porte-avion", "station-de-traitement-des-eaux", "station-petroliere", "territoire-du-yokai",
            "usine-portuaire");
    private static final String FOLDER = "nests";
    /** The old file has a name written with a wrong encoding, and YAML refuses these characters. */
    private static final String CONTROL_CHARACTERS = "[\\x7F-\\x9F]";

    private final Path m_data;
    private final Path m_legacy;

    /**
     * Create the installer.
     *
     * @param _data   the folder of the plugin
     * @param _legacy the old file, which may not exist
     */
    public NestInstaller(Path _data, Path _legacy)
    {
        this.m_data = _data;
        this.m_legacy = _legacy;
    }

    /**
     * Get the folder of the nests.
     *
     * @return the folder, which exists after the installation
     */
    public Path folder()
    {
        return m_data.resolve(FOLDER);
    }

    /**
     * Create the files, unless the folder already exists.
     *
     * @return what the administrators must check by hand
     */
    public List<String> install()
    {
        if (Files.exists(folder()))
        {
            return List.of();
        }
        try
        {
            Map<String, YamlConfiguration> files = readShipped();
            List<String> doubts = copyLegacy(files);
            Files.createDirectories(folder());
            for (Map.Entry<String, YamlConfiguration> file : files.entrySet())
            {
                Files.writeString(folder().resolve(file.getKey() + NestFiles.EXTENSION), file.getValue().saveToString());
            }
            return doubts;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("Could not create the files of the nests", e);
        }
    }

    private static Map<String, YamlConfiguration> readShipped() throws IOException
    {
        Map<String, YamlConfiguration> files = new TreeMap<>();
        for (String id : SHIPPED)
        {
            String name = FOLDER + "/" + id + NestFiles.EXTENSION;
            try (InputStream stream = NestInstaller.class.getClassLoader().getResourceAsStream(name))
            {
                if (stream == null)
                {
                    throw new IllegalStateException("The plugin does not contain " + name);
                }
                files.put(id, parse(new String(stream.readAllBytes(), StandardCharsets.UTF_8), name));
            }
        }
        return files;
    }

    private List<String> copyLegacy(Map<String, YamlConfiguration> _files) throws IOException
    {
        List<String> doubts = new ArrayList<>();
        if (Files.notExists(m_legacy))
        {
            return doubts;
        }
        YamlConfiguration old = parse(Files.readString(m_legacy).replaceAll(CONTROL_CHARACTERS, ""),
                m_legacy.toString());
        for (String id : old.getKeys(false))
        {
            ConfigurationSection nest = old.getConfigurationSection(id);
            if (nest == null || !NestFiles.isValidId(id))
            {
                doubts.add(id + ": not copied, because the name of a nest has only small letters without accents, numbers "
                        + "and dashes");
            }
            else
            {
                doubts.addAll(LegacyNest.copy(id, nest, _files.computeIfAbsent(id, unknown -> new YamlConfiguration())));
            }
        }
        return doubts;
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
