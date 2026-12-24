package fr.byxis.fireland.notebook.page;

/**
 * What a fact changed on a page.
 *
 * @param page the page
 * @param kind what changed
 */
public record PageChange(Page page, Kind kind)
{
    /**
     * What a player is told.
     */
    public enum Kind
    {
        /** The page appears. A page with a single line is never announced as complete. */
        DISCOVERED,
        /** The page has something new. */
        FILLED,
        /** The last line of the page is written. */
        COMPLETED
    }
}
