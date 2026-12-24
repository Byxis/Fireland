package fr.byxis.fireland.world.note;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a text into the pages of a book, between two words. A page has 14 lines, and the widest letters fill a line with 19 of
 * them, so a page never holds more than it can show.
 */
public final class NotePages
{
    private static final int LINE_LENGTH = 19;
    private static final int PAGE_LINES = 14;
    private static final int PAGE_LENGTH = LINE_LENGTH * PAGE_LINES;
    private static final String SPACES = " +";

    private final List<String> m_pages = new ArrayList<>();
    private final StringBuilder m_page = new StringBuilder();
    private int m_lines = 1;
    private int m_column;

    private NotePages()
    {
    }

    /**
     * Cut a text.
     *
     * @param _text the text
     * @return the pages, none if the text is blank
     */
    public static List<String> split(String _text)
    {
        NotePages pages = new NotePages();
        _text.strip().lines().forEach(pages::addParagraph);
        pages.endPage();
        return List.copyOf(pages.m_pages);
    }

    private void addParagraph(String _paragraph)
    {
        if (!m_page.isEmpty())
        {
            startLine('\n', 1);
        }
        for (String word : _paragraph.strip().split(SPACES))
        {
            for (int start = 0; start < word.length(); start += PAGE_LENGTH)
            {
                addWord(word.substring(start, Math.min(word.length(), start + PAGE_LENGTH)));
            }
        }
    }

    private void addWord(String _word)
    {
        int wordLines = (_word.length() - 1) / LINE_LENGTH + 1;
        if (m_column > 0 && m_column + 1 + _word.length() <= LINE_LENGTH)
        {
            m_page.append(' ');
            m_column++;
        }
        else if (m_column > 0)
        {
            startLine(' ', wordLines);
        }
        else if (m_lines + wordLines - 1 > PAGE_LINES)
        {
            endPage();
        }
        m_page.append(_word);
        m_lines += wordLines - 1;
        m_column += _word.length() - (wordLines - 1) * LINE_LENGTH;
    }

    private void startLine(char _separator, int _neededLines)
    {
        if (m_lines + _neededLines > PAGE_LINES)
        {
            endPage();
            return;
        }
        m_page.append(_separator);
        m_lines++;
        m_column = 0;
    }

    private void endPage()
    {
        String page = m_page.toString().strip();
        if (!page.isEmpty())
        {
            m_pages.add(page);
        }
        m_page.setLength(0);
        m_lines = 1;
        m_column = 0;
    }
}
