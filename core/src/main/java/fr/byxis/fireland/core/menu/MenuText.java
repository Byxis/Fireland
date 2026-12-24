package fr.byxis.fireland.core.menu;

import java.util.List;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * A number written on the drawing of a menu. The positions are in pixels of the interface, from the top left of the chest.
 *
 * @param font  the letters
 * @param x     the left of the text
 * @param y     the top of the text. The resource pack must have the font for this height
 * @param text  what to write
 * @param color its color
 */
public record MenuText(MenuFont font, int x, int y, String text, TextColor color)
{
    private static final String TOKEN = "\u26C1";

    /**
     * Write a text in the middle of a place.
     *
     * @param _font    the letters
     * @param _centerX the middle of the place
     * @param _y       the top of the text
     * @param _text    what to write
     * @param _color   its color
     * @return the text
     */
    public static MenuText centered(MenuFont _font, int _centerX, int _y, String _text, TextColor _color)
    {
        return new MenuText(_font, _centerX - (_font.widthOf(_text) - 1) / 2, _y, _text, _color);
    }

    /**
     * Write the symbol of the tokens just after the number, in its own colors.
     *
     * @return the number and the symbol
     */
    public List<MenuText> withToken()
    {
        return List.of(this, new MenuText(font, end(), y, TOKEN, NamedTextColor.WHITE));
    }

    /**
     * Get the place just after the text.
     *
     * @return the horizontal position
     */
    public int end()
    {
        return x + font.widthOf(text);
    }
}
