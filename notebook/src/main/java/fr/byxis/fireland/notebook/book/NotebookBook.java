package fr.byxis.fireland.notebook.book;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestStatus;
import fr.byxis.fireland.notebook.NotebookMessage;
import fr.byxis.fireland.notebook.page.CreaturePage;
import fr.byxis.fireland.notebook.page.GuidePage;
import fr.byxis.fireland.notebook.page.NestPage;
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
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Formatter;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.entity.Player;

/**
 * Writes the notebook of a player as the pages of a book: the summary first, then the known pages, each followed by its letter.
 */
public class NotebookBook
{
    /** The lines of a page of the summary, without its title and the name of the part. */
    static final int ROWS = 11;
    /** Fewer nests on a page, because a name and its wait can need two lines without the resource pack. */
    private static final int NEST_ROWS = 7;
    private static final int PAPER_TITLE_LENGTH = 16;
    private static final Component DONE = Component.text("\u2714 ", TextColor.color(0xA32D24));
    private static final Component TO_FILL = Component.text("\u25a1 ");
    private static final String BETWEEN_LINKS = "   ";
    private static final String CUT = "\u2026";
    private static final BookStyle PLAIN = new PlainStyle();
    private static final BookStyle DRAWN = new DrawnStyle();
    private static final String READ = "/notebook read ";

    private final Messages m_messages;
    private final Pages m_pages;
    private final PageTexts m_texts;
    private final Notes m_notes;
    private final NestWriter m_nests;
    private final Predicate<Player> m_drawings;

    /**
     * Create the writer.
     *
     * @param _messages the texts around the pages
     * @param _pages    the pages
     * @param _texts    what the pages say
     * @param _notes    the notes of the map, to read them again
     * @param _nests    tells where a player stands with a nest
     * @param _drawings tells whether the game of a player has the resource pack
     */
    public NotebookBook(Messages _messages, Pages _pages, PageTexts _texts, Notes _notes,
            BiFunction<UUID, String, Optional<NestStatus>> _nests, Predicate<Player> _drawings)
    {
        this.m_messages = _messages;
        this.m_pages = _pages;
        this.m_texts = _texts;
        this.m_notes = _notes;
        this.m_nests = new NestWriter(_messages, _nests);
        this.m_drawings = _drawings;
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
                + Math.ceilDiv(m_pages.of(NestPage.class).size(), NEST_ROWS)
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
        addSummary(book, _player, NotebookMessage.GUIDE, rows(_player, _progress, GuidePage.class, numbers), ROWS);
        addSummary(book, _player, NotebookMessage.CREATURES, rows(_player, _progress, CreaturePage.class, numbers), ROWS);
        addSummary(book, _player, NotebookMessage.NESTS, rows(_player, _progress, NestPage.class, numbers), NEST_ROWS);
        addSummary(book, _player, NotebookMessage.PLACES, rows(_player, _progress, PlacePage.class, numbers), ROWS);
        addSummary(book, _player, NotebookMessage.PAPERS, papers, ROWS);
        book.addAll(pages);
        return List.copyOf(book);
    }

    private static int countSummaryPages(int _rows)
    {
        return Math.ceilDiv(_rows, ROWS);
    }

    private void addSummary(List<Component> _book, Player _player, NotebookMessage _part, List<Component> _rows,
            int _rowsOnAPage)
    {
        BookStyle style = styleOf(_player);
        for (int start = 0; start < _rows.size(); start += _rowsOnAPage)
        {
            List<Component> lines = new ArrayList<>();
            lines.add(style.title(read(_player, NotebookMessage.TITLE)));
            lines.add(Component.empty());
            lines.add(m_messages.text(_player, _part));
            lines.addAll(_rows.subList(start, Math.min(_rows.size(), start + _rowsOnAPage)));
            _book.add(style.page(join(lines)));
        }
    }

    private BookStyle styleOf(Player _player)
    {
        return m_drawings.test(_player) ? DRAWN : PLAIN;
    }

    private String read(Player _player, NotebookMessage _text)
    {
        return PlainTextComponentSerializer.plainText().serialize(m_messages.text(_player, _text));
    }

    private <T extends Page> List<Component> rows(Player _player, Progress _progress, Class<T> _kind, Map<Page, Integer> _numbers)
    {
        Language language = m_messages.languageOf(_player);
        return m_pages.of(_kind).stream().map(page -> page.isKnown(_progress)
                ? Component.textOfChildren(page.isComplete(_progress) ? DONE : TO_FILL,
                        writeTitle(_player, page, m_texts.of(page, language).title()))
                        .clickEvent(ClickEvent.changePage(_numbers.get(page)))
                : m_messages.text(_player, NotebookMessage.UNKNOWN)).toList();
    }

    private Component writeTitle(Player _player, Page _page, String _title)
    {
        return _page instanceof NestPage nest ? m_nests.summary(_player, nest, _title, styleOf(_player)) : Component.text(_title);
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
        BookStyle style = styleOf(_player);
        List<Component> lines = new ArrayList<>();
        lines.add(style.title(text.title()));
        lines.addAll(style.sketch(_page.sketch(), _page instanceof NestPage && _page.isComplete(_progress)));
        switch (_page)
        {
            case CreaturePage creature -> lines.add(m_messages.text(_player, NotebookMessage.KILLED,
                    Formatter.number("number", _progress.killsOf(creature.creature()))));
            case NestPage nest -> lines.addAll(m_nests.page(_player, nest, _progress, style));
            case PlacePage place -> addPlace(lines, _player, _progress, place);
            case GuidePage guide ->
            {
            }
        }
        int known = _page instanceof CreaturePage ? _page.written(_progress) : text.lines().size();
        for (int line = 0; line < text.lines().size(); line++)
        {
            lines.add(line < known ? Component.text(text.lines().get(line))
                    : style.missing(m_messages.text(_player, NotebookMessage.UNKNOWN), line));
        }

        List<Component> letter = _page.isComplete(_progress) ? writeText(_player, text.letter()) : List.of();
        Component links = m_messages.text(_player, NotebookMessage.BACK).clickEvent(ClickEvent.changePage(1));
        lines.add(letter.isEmpty() ? links : Component.textOfChildren(links, Component.text(BETWEEN_LINKS),
                m_messages.text(_player, NotebookMessage.READ_LETTER).clickEvent(ClickEvent.changePage(_number + 1))));
        List<Component> pages = new ArrayList<>(List.of(style.page(join(lines))));
        pages.addAll(letter);
        return pages;
    }

    /**
     * Write a long text, such as a paper of the map.
     *
     * @param _player the reader
     * @param _text   the text
     * @return as many pages as it needs, none if the text is blank
     */
    public List<Component> writeText(Player _player, String _text)
    {
        BookStyle style = styleOf(_player);
        return NotePages.split(_text).stream().map(page -> style.page(Component.text(page))).toList();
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
