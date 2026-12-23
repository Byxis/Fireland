package fr.byxis.fireland.hub.welcome;

import java.time.Duration;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of the {@code welcome} section of {@code hub.yml}.
 *
 * @param rulesVersion the version of the rules that everyone must accept
 * @param minimumAge   the age to play on the server
 * @param timeToAnswer the time to answer every window. {@code core} forgets a player who takes 10 minutes to enter
 */
public record WelcomeSettings(int rulesVersion, int minimumAge, Duration timeToAnswer)
{
    private static final int MAXIMUM_MINUTES = 9;

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     * @throws IllegalStateException if a value is not a whole number that is allowed
     */
    public static WelcomeSettings from(ConfigurationSection _file)
    {
        return new WelcomeSettings(
                read(_file, "welcome.rules-version", Integer.MAX_VALUE),
                read(_file, "welcome.minimum-age", Integer.MAX_VALUE),
                Duration.ofMinutes(read(_file, "welcome.minutes-to-answer", MAXIMUM_MINUTES)));
    }

    private static int read(ConfigurationSection _file, String _path, int _maximum)
    {
        if (_file.get(_path) instanceof Integer value && value > 0 && value <= _maximum)
        {
            return value;
        }
        throw new IllegalStateException("hub.yml: " + _path + " must be a whole number from 1 to " + _maximum);
    }
}
