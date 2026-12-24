package fr.byxis.fireland.nest.file;

import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.DifficultyBonus;
import fr.byxis.fireland.nest.wave.WaveSizes;
import java.time.Duration;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values common to all the nests, from the part {@code nest} of {@code config.yml}.
 *
 * @param world              the name of the world of the nests
 * @param hallLimit          how long a group can stay in the hall
 * @param expeditionLimit    how long an expedition can last
 * @param chestsLimit        how long a group can stay after a success
 * @param cooldown           how long a player waits after a success, when the nest does not say it
 * @param rewardDelay        how long before the same nest gives its rewards again
 * @param sizes              how the size of the group changes the number of monsters. It also gives the largest group
 * @param revivalPermission  what a player needs to revive another one
 * @param bonuses            what each difficulty adds to the rewards
 */
public record NestSettings(String world, Duration hallLimit, Duration expeditionLimit, Duration chestsLimit,
                           Duration cooldown, Duration rewardDelay, WaveSizes sizes, String revivalPermission,
                           Map<Difficulty, DifficultyBonus> bonuses)
{
    private static final String DURATION = "a duration such as 30m, 12h or 7d";

    /**
     * Copy the bonuses.
     */
    public NestSettings
    {
        bonuses = Map.copyOf(bonuses);
    }

    /**
     * Read the values.
     *
     * @param _values the part {@code nest} of the file
     * @return the settings
     * @throws IllegalArgumentException if a value is wrong, with every mistake
     */
    public static NestSettings read(ConfigurationSection _values)
    {
        CheckedSection values = CheckedSection.of(_values);
        CheckedSection difficulties = values.section("difficulties");
        Map<Difficulty, DifficultyBonus> bonuses = new EnumMap<>(Difficulty.class);
        for (Difficulty difficulty : Difficulty.values())
        {
            CheckedSection bonus = difficulties.section(difficulty.name().toLowerCase(Locale.ROOT).replace('_', '-'));
            bonuses.put(difficulty, new DifficultyBonus(bonus.decimal("loot-bonus", 0), bonus.optionalNumber("tokens")));
        }
        List<Double> factors = _values.getDoubleList("size-factors");
        if (!WaveSizes.areValid(factors))
        {
            values.mistake("size-factors", "must have a number above zero for each size of group");
            factors = List.of(1.0);
        }
        NestSettings settings = new NestSettings(values.text("world"), duration(values, "hall-limit"),
                duration(values, "expedition-limit"), duration(values, "chests-limit"), duration(values, "cooldown"),
                duration(values, "reward-delay"), new WaveSizes(factors), values.text("revival-permission"), bonuses);
        if (!values.mistakes().isEmpty())
        {
            throw new IllegalArgumentException("The part nest of config.yml is wrong: "
                    + String.join(", ", values.mistakes()));
        }
        return settings;
    }

    /**
     * Get how many players a group can have.
     *
     * @return the size of the largest group
     */
    public int largestGroup()
    {
        return sizes.factors().size();
    }

    private static Duration duration(CheckedSection _values, String _key)
    {
        return _values.parsed(_key, NestText::duration, DURATION, Duration.ZERO);
    }
}
