package fr.byxis.fireland.notebook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.notebook.player.Fact;
import fr.byxis.fireland.notebook.player.Progress;
import java.io.IOException;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.GameMode;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class NotebooksTest
{
    private static final Fact KILL = new Fact(Fact.Kind.CREATURE, "Infecte");
    private static final Fact NOTE = new Fact(Fact.Kind.NOTE, "plant-1");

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

    private void record(Fact _fact)
    {
        m_server.notebooks().record(m_server.player(), _fact);
    }

    private String actionBar()
    {
        Component text = m_server.player().nextActionBar();
        return text == null ? null : PlainTextComponentSerializer.plainText().serialize(text);
    }

    @Test
    void announcesANewPageThenACompleteOne()
    {
        record(KILL);
        assertEquals("notebook.new-page", actionBar());

        record(KILL);
        assertNull(actionBar());

        record(KILL);
        assertNull(actionBar());

        record(KILL);
        assertEquals(List.of("Infecté / notebook.page-complete"), m_server.player().titles());
        assertEquals(4, m_server.notebooks().progressOf(m_server.player()).killsOf("Infecte"));
    }

    @Test
    void announcesAPaperOnceWhenItsPlaceIsUnknown()
    {
        record(NOTE);
        assertEquals("notebook.paper-kept", actionBar());

        record(NOTE);
        assertNull(actionBar());
    }

    @Test
    void announcesSomethingNewOnAKnownPage()
    {
        record(new Fact(Fact.Kind.REGION, "centrale"));
        assertEquals("notebook.new-page", actionBar());

        record(NOTE);
        assertEquals("notebook.page-filled", actionBar());
    }

    @ParameterizedTest
    @EnumSource(value = GameMode.class, names = {"CREATIVE", "SPECTATOR"})
    void keepsNothingForTheStaff(GameMode _mode)
    {
        m_server.player().setGameMode(_mode);

        record(KILL);

        assertEquals(Progress.START, m_server.notebooks().progressOf(m_server.player()));
    }

    @Test
    void marksAPageWithSomethingNewUntilTheNextOpening()
    {
        record(KILL);

        assertEquals(Set.of("infected"), m_server.notebooks().progressOf(m_server.player()).news());

        m_server.opener().open(m_server.player());

        assertEquals(Set.of(), m_server.notebooks().progressOf(m_server.player()).news());
    }

    @Test
    void forgetsWhatNoPageUses()
    {
        record(new Fact(Fact.Kind.REGION, "other"));

        assertEquals(Progress.START, m_server.notebooks().progressOf(m_server.player()));
    }
}
