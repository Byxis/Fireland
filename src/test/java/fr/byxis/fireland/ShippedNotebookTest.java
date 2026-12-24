package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.Translations;
import fr.byxis.fireland.notebook.book.NotebookBook;
import fr.byxis.fireland.notebook.page.CreaturePage;
import fr.byxis.fireland.notebook.page.GuidePage;
import fr.byxis.fireland.notebook.page.NotebookFile;
import fr.byxis.fireland.notebook.page.PageTexts;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import fr.byxis.fireland.world.note.Notes;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ShippedNotebookTest
{
    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_LINES = 14;
    private static final int WIDEST_LETTER = 6;
    private static final Map<Integer, String> NARROW_LETTERS = Map.of(2, "!',.:;i|", 3, "`l", 4, " It[]\"", 5, "()fk{}<>");

    @TempDir
    private Path m_folder;
    private ServerMock m_server;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    @ParameterizedTest
    @ValueSource(strings = {"fr", "en"})
    void everyPageFitsInTheBook(String _language)
    {
        ClassLoader resources = getClass().getClassLoader();
        Pages pages = NotebookFile.load(m_folder, resources);
        NotebookBook book = new NotebookBook(new Messages(Translations.load(m_folder, resources), new Languages()), pages,
                PageTexts.load(m_folder, resources, pages), new Notes(null, null));

        List<String> written = book.write(new Reader(m_server, Locale.of(_language)), complete(pages)).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
        Map<String, Integer> tooLong = written.stream().filter(page -> countLines(page) > PAGE_LINES)
                .collect(Collectors.toMap(page -> page, ShippedNotebookTest::countLines));

        assertTrue(written.size() > pages.all().size());
        assertEquals(Map.of(), tooLong);
    }

    private static Progress complete(Pages _pages)
    {
        Map<String, Integer> kills = new HashMap<>();
        _pages.of(CreaturePage.class).forEach(page -> kills.put(page.creature(), page.thresholds().getLast()));
        Set<Fact> facts = _pages.of(GuidePage.class).stream().flatMap(page -> page.triggers().stream())
                .collect(Collectors.toSet());
        return new Progress(kills, facts);
    }

    private static int countLines(String _page)
    {
        List<Integer> widths = new ArrayList<>();
        for (String line : _page.split("\n", -1))
        {
            widths.add(0);
            for (String word : line.split(" "))
            {
                int width = widths.removeLast();
                int wider = width + (width == 0 ? 0 : widthOf(" ")) + widthOf(word);
                if (width > 0 && wider > PAGE_WIDTH)
                {
                    widths.add(width);
                    wider = widthOf(word);
                }
                widths.add(wider);
            }
        }
        return widths.size();
    }

    private static int widthOf(String _text)
    {
        return _text.chars().map(letter -> NARROW_LETTERS.entrySet().stream()
                .filter(entry -> entry.getValue().indexOf(letter) >= 0).map(Map.Entry::getKey).findFirst()
                .orElse(WIDEST_LETTER)).sum();
    }

    private static final class Reader extends PlayerMock
    {
        private final Locale m_locale;

        private Reader(ServerMock _server, Locale _locale)
        {
            super(_server, "Anna");
            this.m_locale = _locale;
        }

        @Override
        public Pointers pointers()
        {
            return Pointers.builder().withStatic(Identity.UUID, getUniqueId()).withStatic(Identity.LOCALE, m_locale).build();
        }
    }
}
