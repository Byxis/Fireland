package fr.byxis.fireland.survival.infection;

import java.util.Collection;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * How much the armor protects from the infection, as written in {@code armor.yml}.
 *
 * @param materials what a full set of each material removes from the chance, between 0 and 1
 * @param pieces    the share of each piece in a set, between 0 and 1
 */
public record ArmorProtection(Map<String, Double> materials, Map<String, Double> pieces)
{
    /**
     * Copy the maps.
     */
    public ArmorProtection
    {
        materials = Map.copyOf(materials);
        pieces = Map.copyOf(pieces);
    }

    /**
     * Read the protections.
     *
     * @param _file the content of the file
     * @return the protections
     */
    public static ArmorProtection from(ConfigurationSection _file)
    {
        return new ArmorProtection(readNumbers(_file, "infection.materials"), readNumbers(_file, "infection.pieces"));
    }

    private static Map<String, Double> readNumbers(ConfigurationSection _file, String _path)
    {
        Map<String, Double> numbers = new HashMap<>();
        ConfigurationSection values = _file.getConfigurationSection(_path);
        if (values != null)
        {
            values.getKeys(false).forEach(key -> numbers.put(key, values.getDouble(key)));
        }
        return numbers;
    }

    /**
     * Add up the protection of what a player wears.
     *
     * @param _worn the names of the pieces in the game, such as {@code IRON_BOOTS}. Anything else protects from nothing
     * @return the part of the chance that is removed, between 0 and 1
     */
    public double of(Collection<String> _worn)
    {
        return Math.min(1, _worn.stream().mapToDouble(this::ofPiece).sum());
    }

    private double ofPiece(String _name)
    {
        String name = _name.toLowerCase(Locale.ROOT);
        int separator = name.lastIndexOf('_');
        return separator < 0 ? 0 : materials.getOrDefault(name.substring(0, separator), 0.0)
                * pieces.getOrDefault(name.substring(separator + 1), 0.0);
    }
}
