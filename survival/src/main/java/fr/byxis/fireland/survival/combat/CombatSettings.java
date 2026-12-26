package fr.byxis.fireland.survival.combat;

import java.time.Duration;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code combat.yml}.
 *
 * @param length       how long a combat lasts after the last hit
 * @param minimumLevel the level that both players need to fight
 * @param firearms     how many firearms a player can have ready, in the hotbar and in the left hand
 */
public record CombatSettings(Duration length, int minimumLevel, int firearms)
{
    /**
     * Check the values.
     *
     * @throws IllegalArgumentException if a combat has no length, or if no firearm is allowed
     */
    public CombatSettings
    {
        if (!length.isPositive())
        {
            throw new IllegalArgumentException("A combat must last at least one second: " + length);
        }
        if (firearms < 1)
        {
            throw new IllegalArgumentException("A player must have at least one firearm ready: " + firearms);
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
        return new CombatSettings(Duration.ofSeconds(_file.getLong("seconds")), _file.getInt("minimum-level"),
                _file.getInt("firearms"));
    }
}
