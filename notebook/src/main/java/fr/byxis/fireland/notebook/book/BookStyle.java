package fr.byxis.fireland.notebook.book;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;

/**
 * How the pages look. The game of a player without the resource pack would show squares in place of the drawings.
 */
interface BookStyle
{
    /**
     * Write the title of a page.
     *
     * @param _text the title
     * @return one line
     */
    Component title(String _text);

    /**
     * Show the drawing of a page.
     *
     * @param _sketch the name of the drawing, if the page has one
     * @return the lines between the title and the text, at least one
     */
    List<Component> sketch(Optional<String> _sketch);

    /**
     * Show a sentence that the player still has to discover.
     *
     * @param _unknown the text that says so
     * @param _line    the place of the sentence in the page, from 0
     * @return one line
     */
    Component missing(Component _unknown, int _line);

    /**
     * Give its handwriting to a whole page.
     *
     * @param _text the lines of the page
     * @return the page
     */
    Component page(Component _text);
}
