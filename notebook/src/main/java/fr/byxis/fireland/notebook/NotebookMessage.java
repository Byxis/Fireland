package fr.byxis.fireland.notebook;

import fr.byxis.fireland.core.message.MessageKey;

/**
 * The texts of the notebook module. The ones of the pages are in {@code notebook_fr.yml} and {@code notebook_en.yml}.
 */
public enum NotebookMessage implements MessageKey
{
    /** The title of the summary. */
    TITLE("notebook.title"),
    /** The part of the summary with the rules of the game. */
    GUIDE("notebook.guide"),
    /** The part of the summary with the creatures. */
    CREATURES("notebook.creatures"),
    /** The part of the summary with the places. */
    PLACES("notebook.places"),
    /** The part of the summary with the notes already read. */
    PAPERS("notebook.papers"),
    /** A page or a sentence that the player does not know yet. */
    UNKNOWN("notebook.unknown"),
    /** The number of creatures killed. */
    KILLED("notebook.killed"),
    /** The number of papers of a place already read. */
    PAPERS_FOUND("notebook.papers-found"),
    /** The nest of a place is won. */
    NEST_WON("notebook.nest-won"),
    /** The nest of a place is not won. */
    NEST_NOT_WON("notebook.nest-not-won"),
    /** The link to the letter of a complete page. */
    READ_LETTER("notebook.read-letter"),
    /** The link to the summary. */
    BACK("notebook.back"),
    /** A new page, above the hotbar. */
    NEW_PAGE("notebook.new-page"),
    /** A page with something new, above the hotbar. */
    PAGE_FILLED("notebook.page-filled"),
    /** A paper that belongs to no known page, above the hotbar. */
    PAPER_KEPT("notebook.paper-kept"),
    /** A page is complete, under its name on the screen. */
    PAGE_COMPLETE("notebook.page-complete"),
    /** The player never read this paper. */
    PAPER_UNKNOWN("notebook.paper-unknown");

    private final String m_path;

    NotebookMessage(String _path)
    {
        this.m_path = _path;
    }

    @Override
    public String path()
    {
        return m_path;
    }
}
