package fr.byxis.fireland.hub.sidebar;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.hub.nametag.TeamMirror;
import fr.byxis.fireland.hub.player.HubPlayer;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.ScoreboardManager;

/**
 * Give each connected player their own board, and keep it up to date.
 */
public class Sidebars implements Listener
{
    /** The time between two updates, in ticks. */
    public static final long PERIOD_TICKS = 10;

    private final ScoreboardManager m_scoreboards;
    private final Function<Player, Scoreboard> m_teams;
    private final Function<Player, Set<String>> m_nearby;
    private final Function<Player, SidebarContent> m_reader;
    private final SidebarText m_text;
    private final Messages m_messages;
    private final SessionStore<HubPlayer> m_players;
    private final Map<UUID, Board> m_boards = new HashMap<>();

    /**
     * Create the sidebars.
     *
     * @param _scoreboards creates the boards
     * @param _teams       gives the board whose teams a player sees, for the names above the heads
     * @param _nearby      gives the players whose name a player must see
     * @param _reader      reads the values of a player
     * @param _messages    the texts
     * @param _players     the choices of the connected players
     */
    public Sidebars(ScoreboardManager _scoreboards, Function<Player, Scoreboard> _teams,
                    Function<Player, Set<String>> _nearby, Function<Player, SidebarContent> _reader, Messages _messages, SessionStore<HubPlayer> _players)
    {
        this.m_scoreboards = _scoreboards;
        this.m_teams = _teams;
        this.m_nearby = _nearby;
        this.m_reader = _reader;
        this.m_text = new SidebarText(_messages);
        this.m_messages = _messages;
        this.m_players = _players;
    }

    /**
     * Update the board of every player.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        _players.forEach(this::update);
    }

    /**
     * Show the board of a player who arrives, after the other listeners gave them their team.
     *
     * @param _event the arrival
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(PlayerJoinEvent _event)
    {
        update(_event.getPlayer());
    }

    /**
     * Forget the board of a player who leaves.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_boards.remove(_event.getPlayer().getUniqueId());
    }

    private void update(Player _player)
    {
        Board board = m_boards.computeIfAbsent(_player.getUniqueId(), player -> create(_player));
        TeamMirror.copy(m_teams.apply(_player), board.scoreboard(), m_nearby.apply(_player));
        if (m_players.find(_player.getUniqueId()).filter(HubPlayer::isSidebarHidden).isPresent())
        {
            board.hide();
            return;
        }
        Language language = m_messages.languageOf(_player);
        board.show(m_text.title(language), m_text.lines(m_reader.apply(_player), language));
    }

    private Board create(Player _player)
    {
        Board board = new Board(m_scoreboards.getNewScoreboard());
        _player.setScoreboard(board.scoreboard());
        return board;
    }
}
