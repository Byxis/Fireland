package fr.byxis.fireland.survival.infection;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TreeMap;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of one infection.
 *
 * @param duration        how long the player lives without a remedy
 * @param damage          the damage every five seconds, which never kills
 * @param creatures       the creatures of MythicMobs that give it
 * @param creatureAtDeath the creature of MythicMobs that appears when the player dies
 * @param effects         for each effect of the game, its level from each minute
 */
public record KindSettings(Duration duration, double damage, Set<String> creatures, String creatureAtDeath,
                           Map<String, NavigableMap<Long, Integer>> effects)
{
    /**
     * Copy the collections.
     *
     * @throws IllegalArgumentException if the infection has no duration
     */
    public KindSettings
    {
        if (!duration.isPositive())
        {
            throw new IllegalArgumentException("An infection must last at least one minute");
        }
        creatures = Set.copyOf(creatures);
        effects = Map.copyOf(effects);
    }

    /**
     * Read the settings of one infection.
     *
     * @param _values its part of the file
     * @return the settings
     */
    static KindSettings from(ConfigurationSection _values)
    {
        Map<String, NavigableMap<Long, Integer>> effects = new HashMap<>();
        ConfigurationSection written = _values.getConfigurationSection("effects");
        if (written != null)
        {
            written.getKeys(false).forEach(effect -> effects.put(effect, readLevels(written, effect)));
        }
        return new KindSettings(Duration.ofMinutes(_values.getLong("minutes")), _values.getDouble("damage"),
                Set.copyOf(_values.getStringList("creatures")), _values.getString("creature-at-death", ""),
                effects);
    }

    private static NavigableMap<Long, Integer> readLevels(ConfigurationSection _effects, String _effect)
    {
        NavigableMap<Long, Integer> levels = new TreeMap<>();
        ConfigurationSection written = _effects.getConfigurationSection(_effect);
        if (written != null)
        {
            written.getKeys(false).forEach(minute -> levels.put(Long.valueOf(minute), written.getInt(minute)));
        }
        return levels;
    }

    /**
     * Get the effects at a moment of the infection.
     *
     * @param _minute the number of minutes since its start
     * @return the level of each effect, from 1
     */
    public Map<String, Integer> effectsAt(long _minute)
    {
        Map<String, Integer> levels = new HashMap<>();
        effects.forEach((effect, steps) ->
        {
            Map.Entry<Long, Integer> step = steps.floorEntry(_minute);
            if (step != null)
            {
                levels.put(effect, step.getValue());
            }
        });
        return levels;
    }
}
