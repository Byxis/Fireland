package fr.byxis.fireland.nest.file;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.MemoryConfiguration;

/**
 * A part of the file of a nest. A wrong value is noted and replaced by an empty one, so one reading finds every mistake.
 * The values are read without a default of their own, because it would hide the ones that the plugin ships.
 */
final class CheckedSection
{
    private final ConfigurationSection m_values;
    private final String m_path;
    private final List<String> m_mistakes;

    private CheckedSection(ConfigurationSection _values, String _path, List<String> _mistakes)
    {
        this.m_values = _values;
        this.m_path = _path;
        this.m_mistakes = _mistakes;
    }

    static CheckedSection of(ConfigurationSection _file)
    {
        return new CheckedSection(_file, "", new ArrayList<>());
    }

    /**
     * Get what is wrong in the whole file.
     *
     * @return the mistakes, in the order of the reading
     */
    List<String> mistakes()
    {
        return m_mistakes;
    }

    void mistake(String _key, String _problem)
    {
        m_mistakes.add(m_path + _key + " " + _problem);
    }

    Set<String> keys()
    {
        return m_values.getKeys(false);
    }

    boolean has(String _key)
    {
        return m_values.contains(_key);
    }

    /**
     * Refuse a name that means nothing, which is often a typing mistake.
     *
     * @param _keys the known names
     * @return this section
     */
    CheckedSection allowOnly(String... _keys)
    {
        Set<String> known = Set.of(_keys);
        keys().stream().filter(key -> !known.contains(key)).forEach(key -> mistake(key, "is unknown"));
        return this;
    }

    CheckedSection section(String _key)
    {
        ConfigurationSection values = m_values.getConfigurationSection(_key);
        if (values == null)
        {
            mistake(_key, has(_key) ? "must be a group of values" : "is missing");
            values = new MemoryConfiguration();
        }
        return new CheckedSection(values, m_path + _key + ".", m_mistakes);
    }

    /**
     * Get a list of groups of values that can be missing.
     *
     * @param _key its name
     * @return the groups
     */
    List<CheckedSection> sections(String _key)
    {
        List<?> list = m_values.getList(_key, List.of());
        List<CheckedSection> sections = new ArrayList<>();
        for (int i = 0; i < list.size(); i++)
        {
            String name = _key + "[" + (i + 1) + "]";
            if (list.get(i) instanceof Map<?, ?> values)
            {
                sections.add(new CheckedSection(new MemoryConfiguration().createSection("values", values),
                        m_path + name + ".", m_mistakes));
            }
            else
            {
                mistake(name, "must be a group of values");
            }
        }
        return sections;
    }

    boolean flag(String _key)
    {
        if (has(_key) && !m_values.isBoolean(_key))
        {
            mistake(_key, "must be true or false");
        }
        return m_values.getBoolean(_key);
    }

    /**
     * Get a whole number that must exist.
     *
     * @param _key     its name
     * @param _minimum the smallest accepted value
     * @param _maximum the largest accepted value
     * @return the number
     */
    int number(String _key, int _minimum, int _maximum)
    {
        int value = m_values.getInt(_key);
        if (!m_values.isInt(_key) || value < _minimum || value > _maximum)
        {
            mistake(_key, _maximum == Integer.MAX_VALUE ? "must be a whole number of " + _minimum + " or more"
                    : "must be a whole number between " + _minimum + " and " + _maximum);
        }
        return value;
    }

    int optionalNumber(String _key)
    {
        return has(_key) ? number(_key, 0, Integer.MAX_VALUE) : 0;
    }

    /**
     * Get a number that can have decimals, and can be missing.
     *
     * @param _key     its name
     * @param _default its value when it is missing
     * @return the number, which is not negative
     */
    double decimal(String _key, double _default)
    {
        boolean isNumber = m_values.isDouble(_key) || m_values.isInt(_key);
        double value = has(_key) ? m_values.getDouble(_key) : _default;
        if (has(_key) && (!isNumber || !Double.isFinite(value) || value < 0))
        {
            mistake(_key, "must be a number of 0 or more");
        }
        return value;
    }

    Optional<String> optionalText(String _key)
    {
        return has(_key) ? Optional.of(text(_key)) : Optional.empty();
    }

    String text(String _key)
    {
        String value = Objects.requireNonNullElse(m_values.getString(_key), "");
        if (value.isBlank())
        {
            mistake(_key, "is missing or empty");
        }
        return value;
    }

    List<String> texts(String _key)
    {
        return m_values.getStringList(_key);
    }

    /**
     * Get a value written as a text that must exist.
     *
     * @param _key     its name
     * @param _parser  reads the text, or gives nothing if it is wrong
     * @param _format  what the text must be, for the mistake
     * @param _default the value that replaces a wrong one
     * @param <T>      the type of the value
     * @return the value
     */
    <T> T parsed(String _key, Function<String, Optional<T>> _parser, String _format, T _default)
    {
        if (!has(_key))
        {
            mistake(_key, "is missing");
            return _default;
        }
        Optional<T> value = _parser.apply(Objects.requireNonNullElse(m_values.getString(_key), ""));
        if (value.isEmpty())
        {
            mistake(_key, "must be " + _format);
        }
        return value.orElse(_default);
    }
}
