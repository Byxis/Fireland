package fr.byxis.fireland.core.menu;

import net.kyori.adventure.key.Key;

/**
 * A font of the resource pack that writes numbers and signs anywhere in a drawn menu. The game gives no way to move a text down, so the
 * pack holds one file for each height in use.
 */
public enum MenuFont
{
    /** The letters of the game. Only the digits, the signs {@code / % $} and the symbol of the tokens can be measured. */
    TEXT("menu_text", 6),
    /** Digits of five pixels and the sign {@code $}, for a small place. */
    DIGITS("menu_digits", 4),
    /** Colored squares that fill a slot, to show its state behind the item. */
    TILES("menu_tiles", 17),
    /** Boards of three slots with a lamp, to show the state of a place: open, closed or occupied. */
    BOARDS("menu_boards", 53),
    /** Small signs that take the color of their text, except the tokens: a skull, a check mark, the tokens. */
    SIGNS("menu_signs", 8);

    private static final char TOKEN = '\u26C1';
    private static final int TOKEN_WIDTH = 9;
    private static final int DOLLAR_WIDTH = 6;

    private final String m_folder;
    private final int m_letterWidth;

    MenuFont(String _folder, int _letterWidth)
    {
        this.m_folder = _folder;
        this.m_letterWidth = _letterWidth;
    }

    /**
     * Get the font for a height.
     *
     * @param _y the top of the letters, in pixels of the interface from the top of the chest
     * @return the name of the font
     */
    Key at(int _y)
    {
        return Key.key("fireland", m_folder + "/" + _y);
    }

    /**
     * Measure a text.
     *
     * @param _text the text
     * @return its width in pixels, with the empty pixel after each letter
     */
    int widthOf(String _text)
    {
        return _text.chars().map(letter -> switch (letter)
        {
            case TOKEN -> TOKEN_WIDTH;
            case '$' -> DOLLAR_WIDTH;
            default -> m_letterWidth;
        }).sum();
    }
}
