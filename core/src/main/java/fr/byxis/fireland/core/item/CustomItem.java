package fr.byxis.fireland.core.item;

import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;

/**
 * An item that Fireland defines itself.
 *
 * @param material  the Minecraft item it is made of
 * @param model     the number of its model in the resource pack, or 0 for the model of the material
 * @param stackSize how many fit in one slot
 * @param name      the name
 * @param lore      the lines under the name
 */
public record CustomItem(Material material, int model, int stackSize, Component name, List<Component> lore)
{
    /**
     * Create the definition of an item.
     */
    public CustomItem
    {
        lore = List.copyOf(lore);
    }
}
