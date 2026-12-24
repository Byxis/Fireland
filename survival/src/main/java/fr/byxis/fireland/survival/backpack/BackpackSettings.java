package fr.byxis.fireland.survival.backpack;

import java.util.HashMap;
import java.util.Map;
import org.bukkit.configuration.ConfigurationSection;

/**
 * The values of {@code backpacks.yml}.
 *
 * @param places the number of places of each backpack, by the identifier of the item
 */
public record BackpackSettings(Map<String, Integer> places)
{
    /** The largest inventory that the game can show. */
    public static final int MAXIMUM = 54;

    private static final String PLACES = "places";

    /**
     * Copy the places and check them.
     *
     * @throws IllegalArgumentException if a backpack has no place, or more than the game can show
     */
    public BackpackSettings
    {
        places = Map.copyOf(places);
        places.forEach((id, size) ->
        {
            if (size < 1 || size > MAXIMUM)
            {
                throw new IllegalArgumentException("backpacks.yml: " + id + " must have between 1 and " + MAXIMUM + " places");
            }
        });
    }

    /**
     * Read the settings.
     *
     * @param _file the content of the file
     * @return the settings
     */
    public static BackpackSettings from(ConfigurationSection _file)
    {
        Map<String, Integer> places = new HashMap<>();
        ConfigurationSection section = _file.getConfigurationSection(PLACES);
        if (section != null)
        {
            section.getKeys(false).forEach(id -> places.put(id, section.getInt(id)));
        }
        return new BackpackSettings(places);
    }
}
