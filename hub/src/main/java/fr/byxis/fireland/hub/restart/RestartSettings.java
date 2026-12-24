package fr.byxis.fireland.hub.restart;

import java.time.Duration;
import java.util.List;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of the {@code restart} section of {@code hub.yml}.
 *
 * @param announcedAt the moments when a restart is announced, as the time left before it
 */
public record RestartSettings(List<Duration> announcedAt)
{
    private static final String ANNOUNCED_AT = "restart.announced-at";

    /**
     * Copy the list.
     */
    public RestartSettings
    {
        announcedAt = List.copyOf(announcedAt);
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     * @throws IllegalStateException if a moment is not a whole number of seconds above zero
     */
    public static RestartSettings from(ConfigurationSection _file)
    {
        List<?> moments = _file.getList(ANNOUNCED_AT);
        if (moments == null)
        {
            throw new IllegalStateException("hub.yml: " + ANNOUNCED_AT + " is not a list");
        }
        return new RestartSettings(moments.stream().map(RestartSettings::readMoment).toList());
    }

    private static Duration readMoment(Object _value)
    {
        if (_value instanceof Integer seconds && seconds > 0)
        {
            return Duration.ofSeconds(seconds);
        }
        throw new IllegalStateException("hub.yml: " + ANNOUNCED_AT + " has a wrong number of seconds: " + _value);
    }
}
