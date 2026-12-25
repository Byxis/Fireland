package fr.byxis.fireland.core.menu;

import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;

/**
 * Write the title that draws a menu: one character that covers the chest, the numbers on it, then the title on its paper.
 */
final class DrawnTitle
{
    /** How far a drawing moves the text: its width without the empty columns on the right, and one pixel. */
    static final int ADVANCE = 214;

    private static final int DRAWING_X = -28;
    private static final int TEXT_X = 10;
    private static final TextColor INK = TextColor.color(0x3B2A1C);

    private DrawnTitle()
    {
    }

    /**
     * Write the title.
     *
     * @param _font    the font of the drawing
     * @param _drawing its character
     * @param _texts   the numbers
     * @param _title   the title of the menu
     * @return the title that draws everything
     */
    static Component of(Key _font, char _drawing, List<MenuText> _texts, Component _title)
    {
        List<Component> parts = new ArrayList<>();
        parts.add(TitleSpace.move(DRAWING_X - TitleSpace.TITLE_X));
        parts.add(Component.text(_drawing, NamedTextColor.WHITE).font(_font));
        int position = DRAWING_X + ADVANCE;
        for (MenuText text : _texts)
        {
            parts.add(TitleSpace.move(text.x() - position));
            parts.add(Component.text(text.text(), text.color()).font(text.font().at(text.y())));
            position = text.end();
        }
        parts.add(TitleSpace.move(TEXT_X - position));
        parts.add(inInk(_title));
        return Component.textOfChildren(parts.toArray(Component[]::new));
    }

    /**
     * Write a title with the ink of the paper. The colors chosen for the grey chest are hard to read there.
     *
     * @param _text the text
     * @return the text and all its parts in the same color
     */
    private static Component inInk(Component _text)
    {
        return _text.color(INK).children(_text.children().stream().map(DrawnTitle::inInk).toList());
    }
}
