package fr.byxis.fireland.hub.map.border;

import fr.byxis.fireland.hub.map.ZoneState;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Material;

/**
 * The color of the borders of a zone, which tells its state from far away.
 */
public enum BorderColor
{
    /** The builders work on it. */
    BUILDING(Material.LIGHT_BLUE_CONCRETE, 0x4FB4FF),
    /** A reviewer must look at it. */
    SUBMITTED(Material.YELLOW_CONCRETE, 0xFFD23C),
    /** The builders must change it. */
    REFUSED(Material.RED_CONCRETE, 0xFF4A3A),
    /** It is ready for the next update. */
    APPROVED(Material.LIME_CONCRETE, 0x62E05A),
    /** A builder is choosing its corners. */
    SKETCH(Material.WHITE_CONCRETE, 0xFFFFFF);

    private static final int WALL_ALPHA = 0x50;

    private final Material m_post;
    private final int m_rgb;

    BorderColor(Material _post, int _rgb)
    {
        this.m_post = _post;
        this.m_rgb = _rgb;
    }

    /**
     * Get the color of a state.
     *
     * @param _state the state of a zone
     * @return its color
     */
    public static BorderColor of(ZoneState _state)
    {
        return switch (_state)
        {
            case BUILDING -> BUILDING;
            case SUBMITTED -> SUBMITTED;
            case REFUSED -> REFUSED;
            case APPROVED -> APPROVED;
        };
    }

    /**
     * Get the block of the posts.
     *
     * @return the block
     */
    Material post()
    {
        return m_post;
    }

    /**
     * Get the color of the low walls, which let the build appear behind.
     *
     * @return the color
     */
    Color wall()
    {
        return Color.fromARGB(WALL_ALPHA << Integer.SIZE - Byte.SIZE | m_rgb);
    }

    /**
     * Get the color of the texts.
     *
     * @return the color
     */
    TextColor text()
    {
        return TextColor.color(m_rgb);
    }
}
