package fr.byxis.fireland.trade.file;

import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of one entry of a file of the trade module, read with a clear error that names the file and the entry.
 */
public final class FileValues
{
    private static final Pattern DURATION = Pattern.compile("(\\d+)([smh])");
    private static final Pattern RANGE = Pattern.compile("(\\d+)(?:-(\\d+))?");

    private final String m_file;
    private final String m_entry;
    private final Map<String, Object> m_values;

    private FileValues(String _file, String _entry, Map<String, Object> _values)
    {
        this.m_file = _file;
        this.m_entry = _entry;
        this.m_values = _values;
    }

    /**
     * Read an entry written as a section.
     *
     * @param _file    the name of the file
     * @param _entry   the name of the entry
     * @param _section the section, null if the entry is not a section
     * @param _keys    the keys that the entry may have
     * @return the values
     * @throws IllegalStateException if the entry is not a section or has an unknown key
     */
    public static FileValues of(String _file, String _entry, ConfigurationSection _section, Set<String> _keys)
    {
        if (_section == null)
        {
            throw new IllegalStateException(_file + ": " + _entry + " must be a list of values");
        }
        return of(_file, _entry, _section.getValues(false), _keys);
    }

    /**
     * Read an entry written as a map, such as an item of a list.
     *
     * @param _file   the name of the file
     * @param _entry  the name of the entry
     * @param _values the values
     * @param _keys   the keys that the entry may have
     * @return the values
     * @throws IllegalStateException if the entry has an unknown key
     */
    public static FileValues of(String _file, String _entry, Map<?, ?> _values, Set<String> _keys)
    {
        Map<String, Object> values = new HashMap<>();
        _values.forEach((key, value) -> values.put(String.valueOf(key), value));
        FileValues read = new FileValues(_file, _entry, values);
        values.keySet().forEach(key -> read.check(_keys.contains(key), "has an unknown value, " + key));
        return read;
    }

    /**
     * Tell if a key is written.
     *
     * @param _key the key
     * @return whether it has a value
     */
    public boolean has(String _key)
    {
        return m_values.containsKey(_key);
    }

    /**
     * Get the section of a key.
     *
     * @param _key the key
     * @return the section
     * @throws IllegalStateException if the key is not a section
     */
    public ConfigurationSection section(String _key)
    {
        if (m_values.get(_key) instanceof ConfigurationSection section)
        {
            return section;
        }
        throw error("must have a list of values for " + _key);
    }

    /**
     * Get a text.
     *
     * @param _key the key
     * @return the text, never empty
     * @throws IllegalStateException if it is missing or empty
     */
    public String text(String _key)
    {
        Object value = m_values.get(_key);
        check(value != null && !String.valueOf(value).isBlank(), "needs a value for " + _key);
        return String.valueOf(value);
    }

    /**
     * Get a whole number.
     *
     * @param _key     the key
     * @param _minimum the lowest value allowed
     * @return the number
     * @throws IllegalStateException if it is missing, not a whole number or too low
     */
    public int number(String _key, int _minimum)
    {
        Object value = m_values.get(_key);
        check(value instanceof Integer, "needs a whole number for " + _key);
        int number = (Integer) value;
        check(number >= _minimum, "needs at least " + _minimum + " for " + _key);
        return number;
    }

    /**
     * Get a whole number that may be absent.
     *
     * @param _key      the key
     * @param _minimum  the lowest value allowed
     * @param _absent   the value when the key is not written
     * @return the number
     * @throws IllegalStateException if it is not a whole number or too low
     */
    public int number(String _key, int _minimum, int _absent)
    {
        return has(_key) ? number(_key, _minimum) : _absent;
    }

    /**
     * Get a yes or no value that is false when absent.
     *
     * @param _key the key
     * @return the value
     * @throws IllegalStateException if it is not true or false
     */
    public boolean flag(String _key)
    {
        Object value = m_values.getOrDefault(_key, false);
        check(value instanceof Boolean, "needs true or false for " + _key);
        return (Boolean) value;
    }

    /**
     * Get a value of an enum, written in lower or upper case.
     *
     * @param _type the enum
     * @param _key  the key
     * @param <E>   the type of the enum
     * @return the value
     * @throws IllegalStateException if it is missing or unknown
     */
    public <E extends Enum<E>> E choice(Class<E> _type, String _key)
    {
        String text = text(_key);
        try
        {
            return Enum.valueOf(_type, text.toUpperCase(Locale.ROOT).replace('-', '_'));
        }
        catch (IllegalArgumentException e)
        {
            IllegalStateException unknown = error("has an unknown " + _key + ", " + text);
            unknown.initCause(e);
            throw unknown;
        }
    }

    /**
     * Get a duration written like {@code 45s}, {@code 20m} or {@code 2h}.
     *
     * @param _key the key
     * @return the duration
     * @throws IllegalStateException if it is missing or not written that way
     */
    public Duration duration(String _key)
    {
        Matcher matcher = DURATION.matcher(text(_key));
        check(matcher.matches(), "needs a duration like 45s, 20m or 2h for " + _key);
        long amount = Long.parseLong(matcher.group(1));
        return switch (matcher.group(2))
        {
            case "s" -> Duration.ofSeconds(amount);
            case "m" -> Duration.ofMinutes(amount);
            default -> Duration.ofHours(amount);
        };
    }

    /**
     * Get a range written like {@code 2-10}, or one number.
     *
     * @param _key the key
     * @return the lowest and the highest value
     * @throws IllegalStateException if it is missing or not written that way
     */
    public int[] range(String _key)
    {
        Matcher matcher = RANGE.matcher(text(_key));
        check(matcher.matches(), "needs a number or a range like 2-10 for " + _key);
        int minimum = Integer.parseInt(matcher.group(1));
        int maximum = matcher.group(2) == null ? minimum : Integer.parseInt(matcher.group(2));
        return new int[] {minimum, maximum};
    }

    /**
     * Get every key that is written.
     *
     * @return the keys
     */
    public Set<String> keys()
    {
        return Set.copyOf(m_values.keySet());
    }

    /**
     * Refuse the entry if a condition is false.
     *
     * @param _valid   the condition
     * @param _problem what is wrong, read after the name of the entry
     * @throws IllegalStateException if the condition is false
     */
    public void check(boolean _valid, String _problem)
    {
        if (!_valid)
        {
            throw error(_problem);
        }
    }

    /**
     * Create the error of this entry.
     *
     * @param _problem what is wrong, read after the name of the entry
     * @return the error, to throw
     */
    public IllegalStateException error(String _problem)
    {
        return new IllegalStateException(m_file + ": " + m_entry + " " + _problem);
    }
}
