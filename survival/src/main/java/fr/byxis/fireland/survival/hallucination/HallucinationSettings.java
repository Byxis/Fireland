package fr.byxis.fireland.survival.hallucination;

import java.time.Duration;
import java.util.Locale;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;

/**
 * The part {@code hallucinations} of {@code infections.yml}.
 *
 * @param isEnabled    whether the infected players imagine things
 * @param start        how far the infection is when they begin, from 0 to 1, excluded
 * @param firstChance  the chance of each throw of the dice at that moment, between 0 and 1
 * @param lastChance   the chance of each throw of the dice just before the death, between 0 and 1
 * @param phantomShare the part of the hallucinations that are a creature, between 0 and 1. The others are footsteps
 * @param creature     the creature of the game that the player believes to see
 * @param phantomTime  how long the creature stays at most
 */
public record HallucinationSettings(boolean isEnabled, double start, double firstChance, double lastChance,
                                    double phantomShare, EntityType creature, Duration phantomTime)
{
    /**
     * Check the values.
     *
     * @throws IllegalArgumentException if the start leaves no time, or if the creature is not a living one
     */
    public HallucinationSettings
    {
        if (start < 0 || start >= 1)
        {
            throw new IllegalArgumentException("The hallucinations must start between 0 and 1, 1 excluded: " + start);
        }
        if (!creature.isAlive() || !creature.isSpawnable())
        {
            throw new IllegalArgumentException("A player cannot imagine this creature: " + creature);
        }
    }

    /**
     * Read the settings.
     *
     * @param _values the part of the file
     * @return the settings
     * @throws IllegalArgumentException if the game has no such creature
     */
    public static HallucinationSettings from(ConfigurationSection _values)
    {
        return new HallucinationSettings(
                _values.getBoolean("enabled"),
                _values.getDouble("start"),
                _values.getDouble("first-chance"),
                _values.getDouble("last-chance"),
                _values.getDouble("creature-share"),
                EntityType.valueOf(_values.getString("creature").toUpperCase(Locale.ROOT)),
                Duration.ofSeconds(_values.getLong("creature-seconds")));
    }
}
