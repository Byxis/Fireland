package fr.byxis.fireland.hub.sidebar;

import io.papermc.paper.scoreboard.numbers.NumberFormat;
import java.util.ArrayList;
import java.util.List;
import net.kyori.adventure.text.Component;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Scoreboard;

/**
 * The scoreboard of one player, from their connection to their departure. Only what changed is sent to them.
 */
public class Board
{
    private static final String OBJECTIVE = "fireland";
    private static final String LINE = "line-";

    private final Scoreboard m_scoreboard;
    private final Objective m_objective;
    private final List<Component> m_lines = new ArrayList<>();
    private Component m_title = Component.empty();
    private boolean m_isVisible;

    /**
     * Create the board, hidden and empty.
     *
     * @param _scoreboard a new scoreboard, for this player only
     */
    public Board(Scoreboard _scoreboard)
    {
        this.m_scoreboard = _scoreboard;
        this.m_objective = _scoreboard.registerNewObjective(OBJECTIVE, Criteria.DUMMY, m_title);
        m_objective.numberFormat(NumberFormat.blank());
    }

    /**
     * Get the scoreboard, which also holds the teams that the player sees.
     *
     * @return the scoreboard
     */
    public Scoreboard scoreboard()
    {
        return m_scoreboard;
    }

    /**
     * Show the sidebar.
     *
     * @param _title the title
     * @param _lines the lines from top to bottom, as many as the time before
     */
    public void show(Component _title, List<Component> _lines)
    {
        if (!_title.equals(m_title))
        {
            m_title = _title;
            m_objective.displayName(_title);
        }
        for (int i = 0; i < _lines.size(); i++)
        {
            write(i, _lines.get(i));
        }
        setVisible(true);
    }

    /**
     * Hide the sidebar.
     */
    public void hide()
    {
        setVisible(false);
    }

    private void write(int _index, Component _line)
    {
        if (_index < m_lines.size() && m_lines.get(_index).equals(_line))
        {
            return;
        }
        Score score = m_objective.getScore(LINE + _index);
        if (_index == m_lines.size())
        {
            m_lines.add(_line);
            score.setScore(-_index);
        }
        else
        {
            m_lines.set(_index, _line);
        }
        score.customName(_line);
    }

    private void setVisible(boolean _isVisible)
    {
        if (_isVisible != m_isVisible)
        {
            m_isVisible = _isVisible;
            m_objective.setDisplaySlot(_isVisible ? DisplaySlot.SIDEBAR : null);
        }
    }
}
