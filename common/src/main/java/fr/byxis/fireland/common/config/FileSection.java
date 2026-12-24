package fr.byxis.fireland.common.config;

import fr.byxis.fireland.core.config.ConfigurationFile;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeSet;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

/**
 * A part of a configuration file whose values are checked. Every error names the file and the wrong value, because it
 * stops the start of the server.
 */
public final class FileSection
{
    private final String m_file;
    private final ConfigurationSection m_values;

    private FileSection(String _file, ConfigurationSection _values)
    {
        this.m_file = _file;
        this.m_values = _values;
    }

    /**
     * Read a file from the folder of the plugin, and create it if it does not exist. A value that is missing from it
     * keeps the shipped one.
     *
     * @param _folder    the folder of the plugin
     * @param _name      the name of the file
     * @param _resources the class loader that holds the shipped file
     * @return the whole file
     */
    public static FileSection load(Path _folder, String _name, ClassLoader _resources)
    {
        YamlConfiguration values = ConfigurationFile.load(_folder, _name, _resources);
        values.options().copyDefaults(true);
        return new FileSection(_name, values);
    }

    /**
     * Read a file without adding the shipped values to it, so something that the administrators removed stays removed.
     * The file is created if it does not exist.
     *
     * @param _folder    the folder of the plugin
     * @param _name      the name of the file
     * @param _resources the class loader that holds the shipped file
     * @return the whole file
     */
    public static FileSection loadAsWritten(Path _folder, String _name, ClassLoader _resources)
    {
        YamlConfiguration values = ConfigurationFile.load(_folder, _name, _resources);
        values.setDefaults(new YamlConfiguration());
        return new FileSection(_name, values);
    }

    /**
     * Get the names of the values.
     *
     * @return the names
     */
    public Set<String> keys()
    {
        return m_values.getKeys(false);
    }

    /**
     * Refuse a name that means nothing, which is often a typing mistake.
     *
     * @param _keys the known names
     */
    public void allowOnly(String... _keys)
    {
        Set<String> known = Set.of(_keys);
        keys().forEach(key -> check(known.contains(key), key, "is unknown"));
    }

    /**
     * Get a part that must exist.
     *
     * @param _key its name
     * @return the part
     */
    public FileSection section(String _key)
    {
        ConfigurationSection values = m_values.getConfigurationSection(_key);
        check(values != null, _key, "is missing, or is not a group of values");
        return new FileSection(m_file, values);
    }

    /**
     * Get the names of the values when they are all numbers.
     *
     * @param _minimum the smallest accepted number
     * @param _maximum the largest accepted number
     * @return the numbers, from the smallest
     */
    public SortedSet<Integer> numberedKeys(int _minimum, int _maximum)
    {
        SortedSet<Integer> numbers = new TreeSet<>();
        for (String key : keys())
        {
            check(key.matches("\\d{1,9}"), key, "must be a number");
            int number = Integer.parseInt(key);
            check(number >= _minimum && number <= _maximum, key, "must be between " + _minimum + " and " + _maximum);
            numbers.add(number);
        }
        return numbers;
    }

    /**
     * Get a whole number that must exist.
     *
     * @param _key     its name
     * @param _minimum the smallest accepted value
     * @return the number
     */
    public int number(String _key, int _minimum)
    {
        return number(_key, _minimum, Integer.MAX_VALUE);
    }

    /**
     * Get a whole number that must exist.
     *
     * @param _key     its name
     * @param _minimum the smallest accepted value
     * @param _maximum the largest accepted value
     * @return the number
     */
    public int number(String _key, int _minimum, int _maximum)
    {
        check(m_values.isInt(_key), _key, "must be a whole number");
        int value = m_values.getInt(_key);
        check(value >= _minimum, _key, "must be at least " + _minimum);
        check(value <= _maximum, _key, "must be at most " + _maximum);
        return value;
    }

    /**
     * Get a list of whole numbers that must exist.
     *
     * @param _key its name
     * @return the numbers, in the order of the file
     */
    public List<Integer> numbers(String _key)
    {
        List<?> values = m_values.getList(_key, List.of());
        check(!values.isEmpty() && values.stream().allMatch(Integer.class::isInstance), _key,
                "must be a list of whole numbers");
        return values.stream().map(Integer.class::cast).toList();
    }

    /**
     * Get a decimal number that must exist.
     *
     * @param _key     its name
     * @param _minimum the smallest accepted value
     * @param _maximum the largest accepted value
     * @return the number
     */
    public double decimal(String _key, double _minimum, double _maximum)
    {
        check(m_values.isDouble(_key) || m_values.isInt(_key), _key, "must be a number");
        double value = m_values.getDouble(_key);
        check(value >= _minimum && value <= _maximum, _key, "must be between " + _minimum + " and " + _maximum);
        return value;
    }

    /**
     * Get a list of texts that must exist, but that can be empty.
     *
     * @param _key its name
     * @return the texts, in the order of the file
     */
    public List<String> texts(String _key)
    {
        List<?> values = m_values.getList(_key);
        check(values != null && values.stream().allMatch(value -> value instanceof String text && !text.isBlank()), _key,
                "must be a list of texts");
        return values.stream().map(String.class::cast).toList();
    }

    /**
     * Get a text that can be missing.
     *
     * @param _key its name
     * @return the text
     */
    public Optional<String> text(String _key)
    {
        Optional<String> text = Optional.ofNullable(m_values.getString(_key));
        text.ifPresent(value -> check(!value.isBlank(), _key, "is empty"));
        return text;
    }

    /**
     * Get a text that must exist.
     *
     * @param _key its name
     * @return the text
     */
    public String requiredText(String _key)
    {
        Optional<String> text = text(_key);
        check(text.isPresent(), _key, "is missing");
        return text.orElseThrow();
    }

    /**
     * Get a whole number that can be missing.
     *
     * @param _key its name
     * @return the number, which is not negative, or 0 if it is missing
     */
    public int optionalNumber(String _key)
    {
        return keys().contains(_key) ? number(_key, 0) : 0;
    }

    /**
     * Stop the start of the server if a value is wrong.
     *
     * @param _valid   whether the value is right
     * @param _key     the name of the value
     * @param _problem what is wrong, after the name of the value
     * @throws IllegalStateException if the value is wrong
     */
    public void check(boolean _valid, String _key, String _problem)
    {
        if (!_valid)
        {
            throw error(_key, _problem);
        }
    }

    /**
     * Create the error that stops the start of the server.
     *
     * @param _key     the name of the wrong value
     * @param _problem what is wrong, after the name of the value
     * @return the error, to throw
     */
    public IllegalStateException error(String _key, String _problem)
    {
        String path = m_values.getCurrentPath();
        String parent = path == null || path.isEmpty() ? "" : path + ".";
        return new IllegalStateException(m_file + ": " + parent + _key + " " + _problem);
    }
}
