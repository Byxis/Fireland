package fr.byxis.fireland.notebook.book;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.notebook.NotebookMessage;
import fr.byxis.fireland.notebook.page.CreaturePage;
import fr.byxis.fireland.notebook.page.GuidePage;
import fr.byxis.fireland.notebook.page.Page;
import fr.byxis.fireland.notebook.page.PageText;
import fr.byxis.fireland.notebook.page.PageTexts;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.page.PlacePage;
import fr.byxis.fireland.notebook.player.Progress;
import fr.byxis.fireland.world.note.NotePages;
import fr.byxis.fireland.world.note.Notes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import org.bukkit.entity.Player;

/**
 * Writes the notebook of a player as the pages of a book: the summary first, then the known pages, each followed by its letter.
 */
public class NotebookBook
{
    /** The lines of a page of the summary, without its title and the name of the part. */
    static final int ROWS = 11;
    private static final int PAPER_TITLE_LENGTH = 16;
    private static final String DONE = "\u2714 ";
    private static final String TO_FILL = "\u25a1 ";
    private static final String CUT = "\u2026";
    private static final String READ = "/notebook read ";

    private final Messages m_messages;
    private final Pages m_pages;
    private final PageTexts m_texts;
    private final Notes m_notes;

    /**
     * Create the writer.
     *
     * @param _messages the texts around the pages
     * @param _pages    the pages
     * @param _texts    what the pages say
     * @param _notes    the notes of the map, to read them again
     */
    public NotebookBook(Messages _messages, Pages _pages, PageTexts _texts, Notes _notes)
    {
        this.m_messages = _messages;
        this.m_pages = _pages;
        this.m_texts = _texts;
        this.m_notes = _notes;
    }

    /**
     * Write the whole notebook.
     *
     * @param _player   the reader
     * @param _progress what they did
     * @return the pages of the book
     */
    public List<Component> write(Player _player, Progress _progress)
    {
        List<Component> papers = papers(_player, _progress);
        int summary = countSummaryPages(m_pages.of(GuidePage.class).size())
                + countSummaryPages(m_pages.of(CreaturePage.class).size())
                + countSummaryPages(m_pages.of(PlacePage.class).size()) + countSummaryPages(papers.size());
        Map<Page, Integer> numbers = new HashMap<>();
        List<Component> pages = new ArrayList<>();
        for (Page page : m_pages.all())
        {
            if (page.isKnown(_progress))
            {
                int number = summary + pages.size() + 1;
                numbers.put(page, number);
                pages.addAll(writePage(_player, _progress, page, number));
            }
        }

        List<Component> book = new ArrayList<>();
        addSummary(book, _player, NotebookMessage.GUIDE, rows(_player, _progress, GuidePage.class, numbers));
        addSummary(book, _player, NotebookMessage.CREATURES, rows(_player, _progress, CreaturePage.class, numbers));
        addSummary(book, _player, NotebookMessage.PLACES, rows(_player, _progress, PlacePage.class, numbers));
        addSummary(book, _player, NotebookMessage.PAPERS, papers);
        book.addAll(pages);
        return List.copyOf(book);
    }

    private static int countSummaryPages(int _rows)
    {
        return Math.ceilDiv(_rows, ROWS);
    }

    private void addSummary(List<Component> _book, Player _player, NotebookMessage _part, List<Component> _rows)
    {
        for (int start = 0; start < _rows.size(); start += ROWS)
        {
            List<Component> lines = new ArrayList<>();
            lines.add(m_messages.text(_player, NotebookMessage.TITLE));
            lines.add(m_messages.text(_player, _part));
            lines.addAll(_rows.subList(start, Math.min(_rows.size(), start + ROWS)));
            _book.add(join(lines));
        }
    }

    private <T extends Page> List<Component> rows(Player _player, Progress _progress, Class<T> _kind, Map<Page, Integer> _numbers)
    {
        Language language = m_messages.languageOf(_player);
        return m_pages.of(_kind).stream().map(page -> page.isKnown(_progress)
                ? Component.text((page.isComplete(_progress) ? DONE : TO_FILL) + m_texts.of(page, language).title())
                        .clickEvent(ClickEvent.changePage(_numbers.get(page)))
                : m_messages.text(_player, NotebookMessage.UNKNOWN)).toList();
    }

    private List<Component> papers(Player _player, Progress _progress)
    {
        Language language = m_messages.languageOf(_player);
        return _progress.notes().stream().flatMap(name -> m_notes.named(name).stream()
                .<Component>map(note -> Component.text(shorten(note.textIn(language)))
                        .clickEvent(ClickEvent.runCommand(READ + name)))).toList();
    }

    private static String shorten(String _text)
    {
        String line = _text.lines().findFirst().orElse("");
        return line.length() <= PAPER_TITLE_LENGTH ? line : line.substring(0, PAPER_TITLE_LENGTH).strip() + CUT;
    }

    private List<Component> writePage(Player _player, Progress _progress, Page _page, int _number)
    {
        PageText text = m_texts.of(_page, m_messages.languageOf(_player));
        List<Component> lines = new ArrayList<>();
        lines.add(Component.text(text.title(), NamedTextColor.DARK_RED, TextDecoration.BOLD));
        switch (_page)
        {
            case CreaturePage creature -> lines.add(m_messages.text(_player, NotebookMessage.KILLED,
                    Formatter.number("number", _progress.killsOf(creature.creature()))));
            case PlacePage place -> addPlace(lines, _player, _progress, place);
            case GuidePage guide ->
            {
            }
        }
        lines.add(Component.empty());
        int known = _page instanceof CreaturePage ? _page.written(_progress) : text.lines().size();
        for (int line = 0; line < text.lines().size(); line++)
        {
            lines.add(line < known ? Component.text(text.lines().get(line)) : m_messages.text(_player, NotebookMessage.UNKNOWN));
        }

        List<String> letter = _page.isComplete(_progress) ? NotePages.split(text.letter()) : List.of();
        if (!letter.isEmpty())
        {
            lines.add(m_messages.text(_player, NotebookMessage.READ_LETTER).clickEvent(ClickEvent.changePage(_number + 1)));
        }
        lines.add(m_messages.text(_player, NotebookMessage.BACK).clickEvent(ClickEvent.changePage(1)));
        List<Component> pages = new ArrayList<>(List.of(join(lines)));
        letter.forEach(page -> pages.add(Component.text(page)));
        return pages;
    }

    private void addPlace(List<Component> _lines, Player _player, Progress _progress, PlacePage _place)
    {
        if (!_place.notes().isEmpty())
        {
            _lines.add(m_messages.text(_player, NotebookMessage.PAPERS_FOUND,
                    Formatter.number("found", _place.notesRead(_progress)), Formatter.number("total", _place.notes().size())));
        }
        if (_place.nest().isPresent())
        {
            _lines.add(m_messages.text(_player,
                    _place.isNestWon(_progress) ? NotebookMessage.NEST_WON : NotebookMessage.NEST_NOT_WON));
        }
    }

    private static Component join(List<Component> _lines)
    {
        return Component.join(JoinConfiguration.newlines(), _lines);
    }
}
