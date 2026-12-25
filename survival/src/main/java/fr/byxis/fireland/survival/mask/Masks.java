package fr.byxis.fireland.survival.mask;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.equipment.Durability;
import java.util.Optional;
import java.util.function.Predicate;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a player wears on the face: the gas mask and the night vision goggles. A netherite helmet protects as a gas mask that
 * never wears out.
 */
public class Masks
{
    private static final String GAS_MASK = "gas_mask";
    private static final String GOGGLES = "night_vision_goggles";

    private final ItemCatalog m_items;
    private final double m_wear;
    private final Predicate<Player> m_hasImages;

    /**
     * Create the service.
     *
     * @param _items     recognizes the masks
     * @param _wear      what a gas mask loses for each damage it stops, in percent
     * @param _hasImages tells if a player loaded the resource pack, which holds the images of the gas mask
     */
    public Masks(ItemCatalog _items, double _wear, Predicate<Player> _hasImages)
    {
        this.m_items = _items;
        this.m_wear = _wear;
        this.m_hasImages = _hasImages;
    }

    /**
     * Recognize an item that can be put on the face with a click.
     *
     * @param _item the item, or null
     * @return its identifier, or empty for any other item
     */
    public Optional<String> identify(ItemStack _item)
    {
        return m_items.identify(_item).filter(id -> id.equals(GAS_MASK) || id.equals(GOGGLES));
    }

    /**
     * Tell if an item is a pair of night vision goggles.
     *
     * @param _item the item, or null
     * @return true for the goggles, even worn out
     */
    public boolean isGoggles(ItemStack _item)
    {
        return identify(_item).filter(GOGGLES::equals).isPresent();
    }

    /**
     * Tell if the air that a player breathes is filtered, which stops the spores and the poison.
     *
     * @param _player the player
     * @return false with a mask that is worn out
     */
    public boolean isFiltering(Player _player)
    {
        ItemStack helmet = _player.getInventory().getHelmet();
        return helmet != null && (helmet.getType() == Material.NETHERITE_HELMET
                || isGasMask(helmet) && Durability.of(helmet) > 0);
    }

    /**
     * Tell if a player looks through the glass of a gas mask.
     *
     * @param _player the player
     * @return true even with a mask that is worn out
     */
    public boolean isWearingGasMask(Player _player)
    {
        return isGasMask(_player.getInventory().getHelmet());
    }

    /**
     * Wear the gas mask of a player out, after it stopped a damage. A netherite helmet does not change.
     *
     * @param _player the player
     */
    public void wearOut(Player _player)
    {
        ItemStack helmet = _player.getInventory().getHelmet();
        if (isGasMask(helmet))
        {
            Durability.lower(helmet, m_wear);
            MaskView.update(helmet, m_hasImages.test(_player));
            _player.getInventory().setHelmet(helmet);
        }
    }

    /**
     * Show the edge of the gas mask around the screen of the player who wears it, with its cracks.
     *
     * @param _player the player
     */
    public void updateView(Player _player)
    {
        ItemStack helmet = _player.getInventory().getHelmet();
        if (isGasMask(helmet) && MaskView.update(helmet, m_hasImages.test(_player)))
        {
            _player.getInventory().setHelmet(helmet);
        }
    }

    private boolean isGasMask(ItemStack _item)
    {
        return identify(_item).filter(GAS_MASK::equals).isPresent();
    }
}
