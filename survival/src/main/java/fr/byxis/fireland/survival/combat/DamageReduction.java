package fr.byxis.fireland.survival.combat;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * How much the armor reduces one kind of damage, as written in {@code armor.yml}.
 *
 * @param percents what each piece removes from the damage, by its name in the game in lower case, such as
 *                 {@code iron_boots}
 */
public record DamageReduction(Map<String, Double> percents)
{
    private static final double WHOLE = 100;

    /**
     * Copy the map.
     */
    public DamageReduction
    {
        percents = Map.copyOf(percents);
    }

    /**
     * Read the pieces that protect from one kind of damage.
     *
     * @param _file the content of the file
     * @param _kind the name of the section
     * @return the reduction
     */
    public static DamageReduction from(ConfigurationSection _file, String _kind)
    {
        Map<String, Double> percents = new HashMap<>();
        ConfigurationSection materials = _file.getConfigurationSection(_kind);
        if (materials != null)
        {
            for (String material : materials.getKeys(false))
            {
                ConfigurationSection pieces = materials.getConfigurationSection(material);
                if (pieces != null)
                {
                    pieces.getKeys(false).forEach(piece -> percents.put(material + "_" + piece, pieces.getDouble(piece)));
                }
            }
        }
        return new DamageReduction(percents);
    }

    /**
     * Reduce a damage.
     *
     * @param _damage the damage
     * @param _worn   the names in the game of what the player wears. Anything unknown protects from nothing
     * @return the damage left, never below zero
     */
    public double apply(double _damage, Collection<String> _worn)
    {
        double percent = _worn.stream()
                .mapToDouble(name -> percents.getOrDefault(name.toLowerCase(Locale.ROOT), 0.0))
                .sum();
        return _damage * Math.max(0, 1 - percent / WHOLE);
    }
}
