package fr.byxis.fireland.notebook.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.notebook.NotebookServer;
import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.world.note.Note;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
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
                "notebook.title\n\nnotebook.places\nnotebook.unknown"), open());
    }

    @Test
    void aGuideAppearsWithItsText()
    {
        record(Fact.Kind.EFFECT, "infested");

        List<String> pages = open();

        assertEquals("notebook.title\n\nnotebook.guide\n\u2714 Infection", pages.getFirst());
        assertEquals("Infection\n\nSoigne-toi\nnotebook.back", pages.getLast());
    }

    @Test
    void hidesTheRemarksStillMissing()
    {
        record(Fact.Kind.CREATURE, "Infecte");

        List<String> pages = open();

        assertEquals("notebook.title\n\nnotebook.creatures\n\u25a1 Infecté", pages.get(1));
        assertEquals("Infecté\n\nnotebook.killed\nIl mord\nnotebook.unknown\nnotebook.back", pages.get(3));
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

        assertEquals(6, pages.size());
        assertEquals("Infecté\n\nnotebook.killed\nIl mord\nLa tête\nnotebook.back   notebook.read-letter", pages.get(3));
        assertEquals("Lettre une", pages.get(4));
        assertEquals("Centrale\n\nnotebook.papers-found\nnotebook.nest-not-won\nAvec un masque\nnotebook.back", pages.get(5));
        assertEquals(List.of(ClickEvent.changePage(4)), links(2));
        assertEquals(List.of(ClickEvent.changePage(6)), links(3));
        assertEquals(List.of(ClickEvent.changePage(1), ClickEvent.changePage(5)), links(4));
    }

    @Test
    void aPaperOpensAgain()
    {
        m_server.place(new Note("Ne descendez pas au sous-sol\nJamais", "", "plant-1"));
        record(Fact.Kind.NOTE, "plant-1");

        assertEquals("notebook.title\n\nnotebook.papers\nNe descendez pas\u2026", open().getLast());
        assertEquals(List.of(ClickEvent.runCommand("/notebook read plant-1")), links(4));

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
