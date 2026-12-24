package fr.byxis.fireland.survival.screen;

import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code screen.yml}, in points of damage that the player really loses.
 *
 * @param lightWound the damage of one second that puts some blood on the screen
 * @param heavyWound the damage of one second that puts a lot of blood
 * @param lightShock the damage of an explosion that makes a short veil
 * @param heavyShock the damage of an explosion that makes the whole screen white
 */
public record ScreenSettings(double lightWound, double heavyWound, double lightShock, double heavyShock)
{
    /**
     * Check the values.
     *
     * @throws IllegalArgumentException if a light effect needs more damage than a heavy one
     */
    public ScreenSettings
    {
        if (lightWound > heavyWound || lightShock > heavyShock)
        {
            throw new IllegalArgumentException("In screen.yml, a light effect cannot need more damage than a heavy one");
        }
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static ScreenSettings from(ConfigurationSection _file)
    {
        return new ScreenSettings(_file.getDouble("wound.light"), _file.getDouble("wound.heavy"),
                _file.getDouble("explosion.light"), _file.getDouble("explosion.heavy"));
    }
}
