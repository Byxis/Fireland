package fr.byxis.fireland.faction;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.DyeColor;

/**
 * The colors that a faction can choose. They are the ones of the names above the heads, except white, which is the one of the
 * players without faction, and red, which looks like an error.
 */
public enum FactionColor
{
    /** Dark red. */
    DARK_RED(NamedTextColor.DARK_RED, DyeColor.RED),
    /** Gold. */
    GOLD(NamedTextColor.GOLD, DyeColor.ORANGE),
    /** Yellow. */
    YELLOW(NamedTextColor.YELLOW, DyeColor.YELLOW),
    /** Light green. */
    GREEN(NamedTextColor.GREEN, DyeColor.LIME),
    /** Dark green. */
    DARK_GREEN(NamedTextColor.DARK_GREEN, DyeColor.GREEN),
    /** Dark aqua. */
    DARK_AQUA(NamedTextColor.DARK_AQUA, DyeColor.CYAN),
    /** Aqua. */
    AQUA(NamedTextColor.AQUA, DyeColor.LIGHT_BLUE),
    /** Dark blue. */
    DARK_BLUE(NamedTextColor.DARK_BLUE, DyeColor.BLUE),
    /** Dark purple. */
    DARK_PURPLE(NamedTextColor.DARK_PURPLE, DyeColor.PURPLE),
    /** Pink. */
    LIGHT_PURPLE(NamedTextColor.LIGHT_PURPLE, DyeColor.MAGENTA),
    /** Light gray, the color of a new faction. */
    GRAY(NamedTextColor.GRAY, DyeColor.LIGHT_GRAY),
    /** Dark gray. */
    DARK_GRAY(NamedTextColor.DARK_GRAY, DyeColor.GRAY),
    /** Black. */
    BLACK(NamedTextColor.BLACK, DyeColor.BLACK);

    private final NamedTextColor m_text;
    private final DyeColor m_dye;

    FactionColor(NamedTextColor _text, DyeColor _dye)
    {
        this.m_text = _text;
        this.m_dye = _dye;
    }

    /**
     * Get the color of the texts.
     *
     * @return the color
     */
    public NamedTextColor text()
    {
        return m_text;
    }

    /**
     * Get the color of the blocks, such as the glass and the banners.
     *
     * @return the closest dye
     */
    public DyeColor dye()
    {
        return m_dye;
    }
}
