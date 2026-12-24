package fr.byxis.fireland.faction;

import java.util.EnumMap;
import java.util.Map;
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

    private final Map<DyeColor, Material> m_blocks = new EnumMap<>(DyeColor.class);

    DyedMaterial()
    {
        for (DyeColor color : DyeColor.values())
        {
            m_blocks.put(color, Material.valueOf(color.name() + "_" + name()));
        }
    }

    /**
     * Get the block of a color.
     *
     * @param _color the color
     * @return the block
     */
    public Material of(DyeColor _color)
    {
        return m_blocks.get(_color);
    }

    /**
     * Tell whether a block is of this kind, in any color.
     *
     * @param _material the block
     * @return true for each of the colors
     */
    public boolean matches(Material _material)
    {
        return m_blocks.containsValue(_material);
    }
}
