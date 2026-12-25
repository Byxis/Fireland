package fr.byxis.fireland.notebook.page;

import java.util.List;

/**
 * What a page says in one language.
 *
 * @param title  its title
 * @param lines  its sentences. A creature has one for each threshold, a nest has none
 * @param letter the piece of the story that a complete page gives, empty if it is not written
 */
public record PageText(String title, List<String> lines, String letter)
{
    /**
     * Copy the sentences, so nothing can change them.
     */
    public PageText
    {
        lines = List.copyOf(lines);
    }
}
