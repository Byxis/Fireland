package fr.byxis.fireland.faction;

import org.bukkit.DyeColor;
import org.bukkit.Material;

/**
 * The blocks that exist in every color.
 */
public enum DyedMaterial
{
    /** A banner on the ground, also used as an icon. */
    BANNER,
    /** A banner on a wall. */
    WALL_BANNER,
    /** A block of glass. */
    STAINED_GLASS,
    /** A thin glass, used in the menus. */
    STAINED_GLASS_PANE,
    /** A block of wool. */
    WOOL;

    /**
     * Get the block of a color.
     *
     * @param _color the color
     * @return the block
     */
    public Material of(DyeColor _color)
    {
        return Material.valueOf(_color.name() + "_" + name());
    }

    /**
     * Tell whether a block is of this kind, in any color.
     *
     * @param _material the block
     * @return true for each of the colors
     */
    public boolean matches(Material _material)
    {
        for (DyeColor color : DyeColor.values())
        {
            if (of(color) == _material)
            {
                return true;
            }
        }
        return false;
    }
}
