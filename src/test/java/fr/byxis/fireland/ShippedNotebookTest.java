package fr.byxis.fireland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.config.ConfigurationFile;
import fr.byxis.fireland.core.message.Languages;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.Translations;
import fr.byxis.fireland.nest.NestStatus;
import fr.byxis.fireland.notebook.book.NotebookBook;
import fr.byxis.fireland.notebook.page.CreaturePage;
import fr.byxis.fireland.notebook.page.GuidePage;
import fr.byxis.fireland.notebook.page.NestPage;
import fr.byxis.fireland.notebook.page.NotebookFile;
import fr.byxis.fireland.notebook.page.Page;
import fr.byxis.fireland.notebook.page.PageTexts;
import fr.byxis.fireland.notebook.page.Pages;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import fr.byxis.fireland.survival.infection.InfectionSettings;
import fr.byxis.fireland.world.note.Notes;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;
import net.kyori.adventure.identity.Identity;
import net.kyori.adventure.pointer.Pointers;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class ShippedNotebookTest
{
    private static final Path FONT = Path.of("resource-pack/assets/fireland/font/notebook.json");
    private static final Path SKETCHES = Path.of("resource-pack/assets/fireland/font/notebook");
    private static final int PAGE_WIDTH = 114;
    private static final int PAGE_LINES = 14;
    private static final int WIDEST_LETTER = 6;
    private static final int WIDEST_SYMBOL = 10;
    private static final char TOKEN = '\u26c1';
    private static final int MOST_TOKENS = 31;
    private static final Duration LONGEST_ENTRY_WAIT = Duration.ofHours(1);
    private static final Duration LONGEST_TOKEN_WAIT = Duration.ofHours(48);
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
    void everyPageFitsInTheBookWithoutTheResourcePack(String _language)
    {
        assertFits(_language, false, ShippedNotebookTest::plainWidthOf);
    }

    @ParameterizedTest
    @ValueSource(strings = {"fr", "en"})
    void everyPageFitsInTheBookWithTheResourcePack(String _language) throws IOException
    {
        NotebookFont font = NotebookFont.read(FONT);

        assertFits(_language, true, letter -> font.widthOf(letter).orElseGet(() -> plainWidthOf(letter)));
    }

    @Test
    void everySketchIsInTheResourcePack()
    {
        List<String> missing = NotebookFile.load(m_folder, getClass().getClassLoader()).all().stream()
                .flatMap(page -> page.sketch().stream())
                .filter(sketch -> Files.notExists(SKETCHES.resolve(sketch + ".json"))).toList();

        assertEquals(List.of(), missing);
    }

    @Test
    void everyCreatureThatInfectsHasADrawnPage()
    {
        ClassLoader resources = getClass().getClassLoader();
        InfectionSettings infections = InfectionSettings.from(ConfigurationFile.load(m_folder, "infections.yml", resources));
        Set<String> drawn = NotebookFile.load(m_folder, resources).of(CreaturePage.class).stream()
                .filter(page -> page.sketch().isPresent()).map(CreaturePage::creature).collect(Collectors.toSet());

        List<String> missing = infections.kinds().values().stream().flatMap(kind -> kind.creatures().stream())
                .filter(creature -> !drawn.contains(creature)).toList();

        assertEquals(List.of(), missing);
    }

    @Test
    void everyBossGuardsANestOfTheNotebook()
    {
        Pages pages = NotebookFile.load(m_folder, getClass().getClassLoader());
        Set<String> nests = pages.of(NestPage.class).stream().map(NestPage::nest).collect(Collectors.toSet());

        List<String> bosses = pages.of(CreaturePage.class).stream().flatMap(page -> page.nest().stream()).toList();

        assertEquals(13, bosses.size());
        assertTrue(nests.containsAll(bosses));
    }

    private void assertFits(String _language, boolean _hasDrawings, IntUnaryOperator _widths)
    {
        for (NestStatus.Access access : NestStatus.Access.values())
        {
            assertFits(_language, _hasDrawings, _widths, new NestStatus(access, LONGEST_ENTRY_WAIT, MOST_TOKENS, LONGEST_TOKEN_WAIT));
        }
    }

    private void assertFits(String _language, boolean _hasDrawings, IntUnaryOperator _widths, NestStatus _nest)
    {
        ClassLoader resources = getClass().getClassLoader();
        Pages pages = NotebookFile.load(m_folder, resources);
        NotebookBook book = new NotebookBook(new Messages(Translations.load(m_folder, resources), new Languages()), pages,
                PageTexts.load(m_folder, resources, pages), new Notes(null, null),
                (player, nest) -> Optional.of(_nest), player -> _hasDrawings);

        List<String> written = book.write(new Reader(m_server, Locale.of(_language)), complete(pages)).stream()
                .map(PlainTextComponentSerializer.plainText()::serialize).toList();
        Map<String, Integer> tooLong = written.stream().filter(page -> countLines(page, _widths) > PAGE_LINES)
                .collect(Collectors.toMap(page -> page, page -> countLines(page, _widths)));

        assertTrue(written.size() > pages.all().size());
        assertEquals(Map.of(), tooLong);
    }

    private static Progress complete(Pages _pages)
    {
        Map<String, Integer> kills = new HashMap<>();
        _pages.of(CreaturePage.class).forEach(page -> kills.put(page.creature(), page.thresholds().getLast()));
        Set<Fact> facts = _pages.of(GuidePage.class).stream().flatMap(page -> page.lines().stream())
                .flatMap(Set::stream)
                .collect(Collectors.toSet());
        _pages.of(NestPage.class).forEach(page -> facts.add(new Fact(Fact.Kind.NEST, page.nest())));
        return new Progress(kills, facts).withNews(_pages.all().stream().map(Page::name).toList());
    }

    private static int countLines(String _page, IntUnaryOperator _widths)
    {
        List<Integer> widths = new ArrayList<>();
        for (String line : _page.split("\n", -1))
        {
            widths.add(0);
            for (String word : line.split(" "))
            {
                int width = widths.removeLast();
                int wider = width + (width == 0 ? 0 : widthOf(" ", _widths)) + widthOf(word, _widths);
                if (width > 0 && wider > PAGE_WIDTH)
                {
                    widths.add(width);
                    wider = widthOf(word, _widths);
                }
                widths.add(wider);
            }
        }
        return widths.size();
    }

    private static int widthOf(String _text, IntUnaryOperator _widths)
    {
        return _text.chars().map(_widths).sum();
    }

    private static int plainWidthOf(int _letter)
    {
        if (_letter == TOKEN)
        {
            return WIDEST_SYMBOL;
        }
        return NARROW_LETTERS.entrySet().stream().filter(entry -> entry.getValue().indexOf(_letter) >= 0)
                .map(Map.Entry::getKey).findFirst().orElse(WIDEST_LETTER);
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
