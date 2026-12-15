package fr.byxis.fireland.survival.thirst;

import org.bukkit.Color;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

/**
 * The bottles of water. Their color tells whether the water is clean: blue, or no color, is clean.
 */
public final class WaterBottles
{
    private static final Color CLEAN = Color.fromRGB(150, 180, 255);
    private static final Color DIRTY = Color.OLIVE;
    private static final int BLUE_OF_CLEAN_WATER = 100;

    private WaterBottles()
    {
    }

    /**
     * Create a bottle.
     *
     * @param _isClean whether the water is clean
     * @return one bottle
     */
    public static ItemStack create(boolean _isClean)
    {
        ItemStack bottle = ItemStack.of(Material.POTION);
        bottle.editMeta(PotionMeta.class, meta ->
        {
            meta.setBasePotionType(PotionType.WATER);
            meta.setColor(_isClean ? CLEAN : DIRTY);
        });
        return bottle;
    }

    /**
     * Tell if an item is a bottle of water.
     *
     * @param _item the item
     * @return true for water, false for any other potion or item
     */
    public static boolean isWater(ItemStack _item)
    {
        return _item.getType() == Material.POTION && _item.getItemMeta() instanceof PotionMeta meta
                && meta.getBasePotionType() == PotionType.WATER;
    }

    /**
     * Tell if a bottle of water is clean.
     *
     * @param _item a bottle of water
     * @return true if its color is blue, or if it has none
     */
    public static boolean isClean(ItemStack _item)
    {
        Color color = ((PotionMeta) _item.getItemMeta()).getColor();
        return color == null || color.getBlue() >= BLUE_OF_CLEAN_WATER;
    }
}
