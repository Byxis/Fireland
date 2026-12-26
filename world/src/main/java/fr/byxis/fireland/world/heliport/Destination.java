package fr.byxis.fireland.world.heliport;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.Language;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;

/**
 * A place where the helicopter goes.
 *
 * @param names     its name in each language
 * @param place     where the player arrives
 * @param price     the price of the travel
 * @param icon      the item shown in the menu
 * @param modelData the number of its texture, or 0 for the ordinary one
 * @param slots     the slots of the menu that it fills
 */
public record Destination(Map<Language, String> names, Place place, int price, Material icon, int modelData,
                          List<Integer> slots)
{
    /**
     * Copy the collections.
     */
    public Destination
    {
        names = Map.copyOf(names);
        slots = List.copyOf(slots);
    }
}
