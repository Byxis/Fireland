package fr.byxis.fireland.survival.thirst;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code thirst.yml}.
 *
 * @param losses               what each movement costs every two seconds
 * @param thirstyAt            the level at which the player can no longer sprint or get health back
 * @param cleanWater           what a clean bottle gives back
 * @param dirtyWater           what a dirty bottle gives back
 * @param witherChance         the chance of the Wither effect after a dirty bottle, between 0 and 1
 * @param infectionChance      the chance of an infection after a dirty bottle, between 0 and 1
 * @param purificationDelays   the delay between two purifications, from the first permission to the last
 */
public record ThirstSettings(Map<Movement, Double> losses, double thirstyAt, double cleanWater, double dirtyWater,
                             double witherChance, double infectionChance, List<Duration> purificationDelays)
{
    /** The number of permissions that allow a purification. */
    public static final int PURIFICATION_LEVELS = 3;

    /**
     * Copy the collections.
     */
    public ThirstSettings
    {
        losses = Map.copyOf(losses);
        purificationDelays = List.copyOf(purificationDelays);
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static ThirstSettings from(ConfigurationSection _file)
    {
        return new ThirstSettings(
                Map.of(Movement.STILL, 0.0,
                        Movement.WALKING, _file.getDouble("loss.walking"),
                        Movement.RUNNING, _file.getDouble("loss.running"),
                        Movement.RUNNING_IN_AIR, _file.getDouble("loss.running-in-air")),
                _file.getDouble("thirsty-at"),
                _file.getDouble("clean-water"),
                _file.getDouble("dirty-water"),
                _file.getDouble("dirty-water-wither-chance"),
                _file.getDouble("dirty-water-infection-chance"),
                IntStream.rangeClosed(1, PURIFICATION_LEVELS)
                        .mapToObj(level -> Duration.ofMinutes(_file.getLong("purification-minutes." + level)))
                        .toList());
    }
}
