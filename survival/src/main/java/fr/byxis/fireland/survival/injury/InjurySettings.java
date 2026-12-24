package fr.byxis.fireland.survival.injury;

import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code injuries.yml}.
 *
 * @param fallDamage           what multiplies the damage of a fall
 * @param softLanding          what multiplies it again on a soft block
 * @param breakChancePerDamage the chance to break a leg for each point of damage, between 0 and 1
 */
public record InjurySettings(double fallDamage, double softLanding, double breakChancePerDamage)
{
    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static InjurySettings from(ConfigurationSection _file)
    {
        return new InjurySettings(_file.getDouble("fall-damage"), _file.getDouble("soft-landing"),
                _file.getDouble("break-chance-per-damage"));
    }
}
