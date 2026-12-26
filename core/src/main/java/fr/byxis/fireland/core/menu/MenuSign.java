package fr.byxis.fireland.core.menu;

import net.kyori.adventure.text.format.TextColor;

/**
 * A small sign written on a drawn menu. It takes the color of the text, except the one of the tokens.
 */
public enum MenuSign
{
    /** The difficulty of a fight. */
    SKULL('\uE000'),
    /** What the player already has. */
    CHECK('\uE001'),
    /** The tokens, in their own colors with a white text. */
    TOKEN('\uE002'),
    /** Two arrows, for a place where the player can travel. */
    TRAVEL('\uE003'),
    /** A padlock, for what the player cannot use yet. */
    LOCK('\uE004');

    private final char m_character;

    MenuSign(char _character)
    {
        this.m_character = _character;
    }

    /**
     * Write the sign.
     *
     * @param _x     the left of the sign
     * @param _y     the top of the sign. The resource pack must have the font for this height
     * @param _color its color
     * @return the drawing
     */
    public MenuText at(int _x, int _y, TextColor _color)
    {
        return repeated(1, _x, _y, _color);
    }

    /**
     * Write the sign several times in a row.
     *
     * @param _count how many times
     * @param _x     the left of the first sign
     * @param _y     the top of the signs. The resource pack must have the font for this height
     * @param _color their color
     * @return the drawing
     */
    public MenuText repeated(int _count, int _x, int _y, TextColor _color)
    {
        return new MenuText(MenuFont.SIGNS, _x, _y, String.valueOf(m_character).repeat(_count), _color);
    }
}
