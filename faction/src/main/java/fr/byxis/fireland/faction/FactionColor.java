package fr.byxis.fireland.faction;

import net.kyori.adventure.text.format.NamedTextColor;

/**
 * The colors that a faction can choose. They are the ones of the names above the heads, except white, which is the one of the
 * players without faction, and red, which looks like an error.
 */
public enum FactionColor
{
    /** Dark red. */
    DARK_RED(NamedTextColor.DARK_RED),
    /** Gold. */
    GOLD(NamedTextColor.GOLD),
    /** Yellow. */
    YELLOW(NamedTextColor.YELLOW),
    /** Light green. */
    GREEN(NamedTextColor.GREEN),
    /** Dark green. */
    DARK_GREEN(NamedTextColor.DARK_GREEN),
    /** Dark aqua. */
    DARK_AQUA(NamedTextColor.DARK_AQUA),
    /** Aqua. */
    AQUA(NamedTextColor.AQUA),
    /** Dark blue. */
    DARK_BLUE(NamedTextColor.DARK_BLUE),
    /** Dark purple. */
    DARK_PURPLE(NamedTextColor.DARK_PURPLE),
    /** Pink. */
    LIGHT_PURPLE(NamedTextColor.LIGHT_PURPLE),
    /** Light gray, the color of a new faction. */
    GRAY(NamedTextColor.GRAY),
    /** Dark gray. */
    DARK_GRAY(NamedTextColor.DARK_GRAY),
    /** Black. */
    BLACK(NamedTextColor.BLACK);

    private final NamedTextColor m_text;

    FactionColor(NamedTextColor _text)
    {
        this.m_text = _text;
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
}
