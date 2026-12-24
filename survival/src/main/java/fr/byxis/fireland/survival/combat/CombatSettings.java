package fr.byxis.fireland.survival.combat;

import java.time.Duration;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code combat.yml}.
 *
 * @param length       how long a combat lasts after the last hit
 * @param minimumLevel the level that both players need to fight
 */
public record CombatSettings(Duration length, int minimumLevel)
{
    /**
     * Check the length.
     *
     * @throws IllegalArgumentException if a combat has no length
     */
    public CombatSettings
    {
        if (!length.isPositive())
        {
            throw new IllegalArgumentException("A combat must last at least one second: " + length);
        }
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static CombatSettings from(ConfigurationSection _file)
    {
        return new CombatSettings(Duration.ofSeconds(_file.getLong("seconds")), _file.getInt("minimum-level"));
    }
}
