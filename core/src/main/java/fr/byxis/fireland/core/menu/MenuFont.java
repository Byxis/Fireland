package fr.byxis.fireland.core.menu;

import java.util.Map;
import net.kyori.adventure.key.Key;

/**
 * A font of the resource pack that writes numbers and signs anywhere in a drawn menu. The game gives no way to move a text down, so the
 * pack holds one file for each height in use.
 */
public enum MenuFont
{
    /** The letters of the game. Only the digits, the signs {@code / % $} and the symbol of the tokens can be measured. */
    TEXT("menu_text", 6, Map.ofEntries(
            Map.entry(' ', 4), Map.entry('!', 2), Map.entry('"', 4), Map.entry('\'', 2), Map.entry('(', 4),
            Map.entry(')', 4), Map.entry('*', 4), Map.entry(',', 2), Map.entry('.', 2), Map.entry(':', 2),
            Map.entry(';', 2), Map.entry('<', 5), Map.entry('>', 5), Map.entry('@', 7), Map.entry('I', 4),
            Map.entry('[', 4), Map.entry(']', 4), Map.entry('`', 3), Map.entry('f', 5), Map.entry('i', 2),
            Map.entry('k', 5), Map.entry('l', 3), Map.entry('t', 4), Map.entry('{', 4), Map.entry('|', 2),
            Map.entry('}', 4), Map.entry('~', 7), Map.entry('\u26C1', 9))),
    /** Digits of five pixels and the sign {@code $}, for a small place. */
    DIGITS("menu_digits", 4, Map.of('\u26C1', 9, '$', 6)),
    /** The squares of {@link MenuTile}. */
    TILES("menu_tiles", 17, Map.of()),
    /** The boards of {@link MenuBoard}. */
    BOARDS("menu_boards", 53, Map.of()),
    /** The signs of {@link MenuSign}. */
    SIGNS("menu_signs", 8, Map.of()),
    /** Capitals, digits, {@code -} and {@code _} of five pixels, for a name in a small place. */
    LETTERS("menu_letters", 4, Map.of('M', 6, 'N', 5, 'Q', 5, 'W', 6)),
    /** The blueprints of the zones of the builders. */
    BLUEPRINTS("menu_blueprints", 53, Map.of()),
    /** The states of these zones, one drawing for each language. */
    STATES("menu_states", 53, Map.of());

    private final String m_folder;
    private final int m_letterWidth;
    private final Map<Character, Integer> m_otherWidths;

    MenuFont(String _folder, int _letterWidth, Map<Character, Integer> _otherWidths)
    {
        this.m_folder = _folder;
        this.m_letterWidth = _letterWidth;
        this.m_otherWidths = _otherWidths;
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
    public int widthOf(String _text)
    {
        return _text.chars().map(letter -> m_otherWidths.getOrDefault((char) letter, m_letterWidth)).sum();
    }
}
