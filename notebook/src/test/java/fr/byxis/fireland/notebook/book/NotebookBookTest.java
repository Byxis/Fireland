package fr.byxis.fireland.notebook.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.nest.NestStatus;
import fr.byxis.fireland.notebook.NotebookServer;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.world.note.Note;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.Duration;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NotebookBookTest
{
    @TempDir
    private Path m_folder;
    private NotebookServer m_server;

    @BeforeEach
    void setUp() throws SQLException, IOException
    {
        m_server = new NotebookServer(m_folder);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private void record(Fact.Kind _kind, String _name)
    {
        m_server.notebooks().record(m_server.player(), new Fact(_kind, _name));
    }

    private List<String> open()
    {
        m_server.opener().open(m_server.player());
        return m_server.player().lastPages();
    }

    private List<ClickEvent> links(int _page)
    {
        return parts(m_server.player().books().getLast().pages().get(_page - 1)).map(Component::clickEvent)
                .filter(link -> link != null).toList();
    }

    private static Stream<Component> parts(Component _text)
    {
        return Stream.concat(Stream.of(_text), _text.children().stream().flatMap(NotebookBookTest::parts));
    }

    @Test
    void aNewPlayerOnlySeesThatSomethingIsMissing()
    {
        assertEquals(List.of("notebook.title\n\nnotebook.guide\nnotebook.unknown",
                "notebook.title\n\nnotebook.creatures\nnotebook.unknown",
                "notebook.title\n\nnotebook.nests\nnotebook.unknown",
                "notebook.title\n\nnotebook.places\nnotebook.unknown"), open());
    }

    @Test
    void aGuideAppearsWithItsText()
    {
        record(Fact.Kind.EFFECT, "infested");

        List<String> pages = open();

        assertEquals("notebook.title\n\nnotebook.guide\n\u2714 Infection (i)", pages.getFirst());
        assertEquals("Infection\n\nSoigne-toi\nnotebook.back", pages.getLast());
    }

    @Test
    void hidesTheRemarksStillMissing()
    {
        record(Fact.Kind.CREATURE, "Infecte");

        List<String> pages = open();

        assertEquals("notebook.title\n\nnotebook.creatures\n\u25a1 Infecté (i)", pages.get(1));
        assertEquals("Infecté\n\nnotebook.killed\nIl mord\nnotebook.unknown\nnotebook.back", pages.get(4));
    }

    @Test
    void theLinksFollowThePagesWithTheirLetters()
    {
        for (int kill = 0; kill < 3; kill++)
        {
            record(Fact.Kind.CREATURE, "Infecte");
        }
        record(Fact.Kind.REGION, "centrale");

        List<String> pages = open();

        assertEquals(7, pages.size());
        assertEquals("Infecté\n\nnotebook.killed\nIl mord\nLa tête\nnotebook.back   notebook.read-letter", pages.get(4));
        assertEquals("Lettre une", pages.get(5));
        assertEquals("Centrale\n\nnotebook.papers-found\nnotebook.nest-not-won\nAvec un masque\nnotebook.back", pages.get(6));
        assertEquals(List.of(ClickEvent.changePage(5)), links(2));
        assertEquals(List.of(ClickEvent.changePage(7)), links(4));
        assertEquals(List.of(ClickEvent.changePage(1), ClickEvent.changePage(6)), links(5));
    }

    @Test
    void aNestTellsWhatThePlayerCanDoThere()
    {
        record(Fact.Kind.NEST_STARTED, "centrale");

        List<String> pages = open();
        assertEquals("notebook.title\n\nnotebook.nests\n\u25a1 La centrale (i)", pages.get(2));
        assertEquals("La centrale\n\nnotebook.nest.boss-unknown\nnotebook.nest.tokens-to-win\nnotebook.nest.free\nnotebook.back",
                pages.get(4));

        m_server.setNest(new NestStatus(NestStatus.Access.OCCUPIED, Duration.ZERO, 0, Duration.ZERO));
        assertEquals("La centrale\n\nnotebook.nest.boss-unknown\nnotebook.nest.occupied\nnotebook.back", open().get(4));
    }

    @Test
    void aNestWithAMistakeInItsFileIsClosed()
    {
        record(Fact.Kind.NEST_STARTED, "centrale");
        m_server.setNest(null);

        assertEquals("La centrale\n\nnotebook.nest.boss-unknown\nnotebook.nest.closed\nnotebook.back", open().get(4));
    }

    @Test
    void aWonNestShowsTheTwoWaits()
    {
        record(Fact.Kind.NEST, "centrale");
        m_server.setNest(new NestStatus(NestStatus.Access.WAITING, Duration.ofHours(1), 8, Duration.ofDays(7)));

        List<String> pages = open();
        assertEquals("notebook.title\n\nnotebook.nests\n\u2714 La centrale notebook.nest.summary-wait (i)", pages.get(2));
        assertEquals("La centrale\n\nnotebook.nest.boss-beaten\nnotebook.nest.tokens-later\nnotebook.nest.waiting\n"
                + "notebook.back   notebook.read-letter", pages.get(4));

        m_server.setNest(new NestStatus(NestStatus.Access.FREE, Duration.ZERO, 8, Duration.ofDays(6)));
        assertTrue(open().get(2).endsWith("\u2714 La centrale notebook.nest.summary-tokens"));

        m_server.setNest(new NestStatus(NestStatus.Access.CLOSED, Duration.ZERO, 8, Duration.ZERO));
        assertTrue(open().get(2).endsWith("\u2714 La centrale"));
        assertTrue(open().get(4).contains("notebook.nest.tokens-again\nnotebook.nest.closed"));
    }

    @Test
    void aPaperOpensAgain()
    {
        m_server.place(new Note("Ne descendez pas au sous-sol\nJamais", "", "plant-1"));
        record(Fact.Kind.NOTE, "plant-1");

        assertEquals("notebook.title\n\nnotebook.papers\nNe descendez pas\u2026", open().getLast());
        assertEquals(List.of(ClickEvent.runCommand("/notebook read plant-1")), links(5));

        m_server.opener().openPaper(m_server.player(), "plant-1");
        assertTrue(m_server.player().lastPages().getFirst().startsWith("Ne descendez pas au sous-sol"));
    }

    @Test
    void aPaperNeverReadStaysClosed()
    {
        m_server.place(new Note("Secret", "", "plant-1"));

        m_server.opener().openPaper(m_server.player(), "plant-1");

        assertTrue(m_server.player().books().isEmpty());
        assertTrue(m_server.player().nextMessage().contains("notebook.paper-unknown"));
    }
}
