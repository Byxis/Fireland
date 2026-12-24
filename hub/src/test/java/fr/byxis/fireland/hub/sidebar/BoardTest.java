package fr.byxis.fireland.hub.sidebar;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.scoreboard.ScoreboardMock;

class BoardTest
{
    private RecordingScoreboard m_screen;
    private Board m_board;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_screen = new RecordingScoreboard(new ScoreboardMock());
        m_board = new Board(m_screen.get());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private void show(String _title, String... _lines)
    {
        m_board.show(Component.text(_title), Stream.of(_lines).<Component>map(Component::text).toList());
    }

    @Test
    void sendsOnlyWhatChanged()
    {
        show("Statistics", "money 1", "bank 2");
        assertEquals(List.of("title Statistics", "line 0", "line 1", "show"), m_screen.takeChanges());

        show("Statistics", "money 1", "bank 2");
        assertEquals(List.of(), m_screen.takeChanges());

        show("Statistics", "money 1", "bank 3");
        assertEquals(List.of("line 1"), m_screen.takeChanges());
        assertEquals(List.of("money 1", "bank 3"), m_screen.lines());
    }

    @Test
    void keepsTwoLinesWithTheSameText()
    {
        show("Statistics", "-", "money", "-");

        assertEquals(List.of("-", "money", "-"), m_screen.lines());
    }

    @Test
    void hidesThenShowsAgain()
    {
        show("Statistics", "money");
        m_board.hide();
        assertFalse(m_screen.isShown());
        m_screen.takeChanges();

        m_board.hide();
        assertEquals(List.of(), m_screen.takeChanges());

        show("Statistics", "money");
        assertTrue(m_screen.isShown());
    }
}
