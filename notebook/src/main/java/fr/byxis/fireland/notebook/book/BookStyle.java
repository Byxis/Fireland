package fr.byxis.fireland.notebook.book;

import java.util.List;
import java.util.Optional;
import net.kyori.adventure.text.Component;

/**
 * How the pages look. The game of a player without the resource pack would show squares in place of the drawings.
 */
interface BookStyle
{
    /** The symbol of the tokens in the whole game. */
    String TOKEN = "\u26c1";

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
     * @param _isDone whether to tick the drawing in red
     * @return the lines between the title and the text, at least one
     */
    List<Component> sketch(Optional<String> _sketch, boolean _isDone);

    /**
     * Show a sentence that the player still has to discover.
     *
     * @param _unknown the text that says so
     * @param _line    the place of the sentence in the page, from 0
     * @return one line
     */
    Component missing(Component _unknown, int _line);

    /**
     * Get the symbol of the tokens, which must stay readable on the paper.
     *
     * @return one letter
     */
    Component token();

    /**
     * Get the mark of a page with something new, to put after its title.
     *
     * @return a space, then a small red "i"
     */
    Component news();

    /**
     * Count the nests on one page of the summary. A name, its wait and its mark can need two lines.
     *
     * @return the number
     */
    int nestRows();

    /**
     * Give its handwriting to a whole page.
     *
     * @param _text the lines of the page
     * @return the page
     */
    Component page(Component _text);
}
