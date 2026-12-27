package fr.byxis.fireland.notebook.page;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.util.Optional;

/**
 * One subject of the notebook. A player knows a page from its first line, and completes it with the last one.
 */
public sealed interface Page permits GuidePage, CreaturePage, NestPage, PlacePage
{
    /**
     * Get the name that the files use for this page.
     *
     * @return the name
     */
    String name();

    /**
     * Get the drawing of the page.
     *
     * @return its name in the resource pack, or empty if the page has only a text
     */
    Optional<String> sketch();

    /**
     * Count what the page has to say.
     *
     * @return the number of lines, at least one
     */
    int total();

    /**
     * Count what a player already knows of the page.
     *
     * @param _progress what the player did
     * @return the number of lines, from 0 for an unknown page to the total for a complete one
     */
    int written(Progress _progress);

    /**
     * Tell whether one sentence of the page is written. The sentences are written in order, unless the page says otherwise.
     *
     * @param _progress what the player did
     * @param _line     the place of the sentence in the page, from 0
     * @return true if the player can read it
     */
    default boolean isWritten(Progress _progress, int _line)
    {
        return _line < written(_progress);
    }

    /**
     * Tell whether a fact can write something on this page.
     *
     * @param _fact the fact
     * @return true if the page waits for it
     */
    boolean uses(Fact _fact);

    /**
     * Tell whether the page exists for a player.
     *
     * @param _progress what the player did
     * @return true if at least one line is written
     */
    default boolean isKnown(Progress _progress)
    {
        return written(_progress) > 0;
    }

    /**
     * Tell whether a player knows everything about the page.
     *
     * @param _progress what the player did
     * @return true if every line is written
     */
    default boolean isComplete(Progress _progress)
    {
        return written(_progress) == total();
    }
}
