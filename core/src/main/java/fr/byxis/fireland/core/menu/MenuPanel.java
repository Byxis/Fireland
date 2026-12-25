package fr.byxis.fireland.core.menu;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Draw the wooden panel that every menu shares over the chest. The resource pack holds one drawing for each number of rows,
 * as a character of a font.
 */
public final class MenuPanel
{
    /** The font of the drawings. */
    static final Key FONT = Key.key("fireland", "menu_panel");
    /** How far a drawing moves the text: its width without the empty columns on the right, and one pixel. */
    static final int ADVANCE = 214;

    private static final char BEFORE_FIRST = '\uE000';
    private static final int PANEL_X = -28;
    private static final int TEXT_X = 10;
    private static final TextColor INK = TextColor.color(0x3B2A1C);

    private MenuPanel()
    {
    }

    /**
     * Draw the panel, with the title on its paper.
     *
     * @param _title the title of the menu
     * @param _rows  the number of rows, from 1 to 6
     * @return the title that draws everything
     */
    static Component of(Component _title, int _rows)
    {
        return Component.textOfChildren(
                TitleSpace.move(PANEL_X - TitleSpace.TITLE_X),
                Component.text((char) (BEFORE_FIRST + _rows), NamedTextColor.WHITE).font(FONT),
                TitleSpace.move(TEXT_X - PANEL_X - ADVANCE),
                inInk(_title));
    }

    /**
     * Write a title with the ink of the paper. The colors chosen for the grey chest are hard to read there.
     *
     * @param _text the text
     * @return the text and all its parts in the same color
     */
    private static Component inInk(Component _text)
    {
        return _text.color(INK).children(_text.children().stream().map(MenuPanel::inInk).toList());
    }
}
