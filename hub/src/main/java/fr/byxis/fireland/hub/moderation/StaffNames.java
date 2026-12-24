package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.hub.moderation.sheet.PlayerState;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * The names above the heads, as the moderators in the mode see them: always visible, with the faction and the combat. There is
 * one team for each player, on a board that nobody looks at: the board of each moderator copies it.
 */
public class StaffNames
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 10;

    private static final Component IN_COMBAT = Component.text("\u2694 ", NamedTextColor.RED);

    private final Scoreboard m_board;
    private final Function<Player, PlayerState> m_reader;

    /**
     * Create the names.
     *
     * @param _board  an empty board that no player sees
     * @param _reader reads the state of a player
     */
    public StaffNames(Scoreboard _board, Function<Player, PlayerState> _reader)
    {
        this.m_board = _board;
        this.m_reader = _reader;
    }

    /**
     * Get the board that holds the names.
     *
     * @return the board, whose teams have the name of their player
     */
    public Scoreboard board()
    {
        return m_board;
    }

    /**
     * Write the names again.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        List<String> names = _players.stream().map(Player::getName).toList();
        List.copyOf(m_board.getTeams()).stream().filter(team -> !names.contains(team.getName())).forEach(Team::unregister);
        _players.forEach(this::write);
    }

    private void write(Player _player)
    {
        PlayerState state = m_reader.apply(_player);
        Optional<Faction> faction = state.faction();
        boolean isFighting = state.fight().isFighting();
        Team team = Optional.ofNullable(m_board.getTeam(_player.getName())).orElseGet(() -> create(_player.getName()));
        team.prefix(isFighting ? IN_COMBAT : Component.empty());
        team.color(isFighting ? NamedTextColor.RED : faction.map(found -> found.color().text()).orElse(null));
        team.suffix(faction.<Component>map(found -> Component.text(" [" + found.name() + "]", found.color().text()))
                .orElseGet(Component::empty));
    }

    private Team create(String _player)
    {
        Team team = m_board.registerNewTeam(_player);
        team.setOption(Team.Option.NAME_TAG_VISIBILITY, Team.OptionStatus.ALWAYS);
        team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        team.addEntry(_player);
        return team;
    }
}
