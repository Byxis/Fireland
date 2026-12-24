package fr.byxis.fireland.hub.nametag;

import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Copy the teams of a scoreboard to the board of a player, because the game only reads the teams of the board that a player
 * sees. Only the differences are written, so nothing is sent when nothing changed.
 */
public final class TeamMirror
{
    private TeamMirror()
    {
    }

    /**
     * Make the teams of a board the same as the ones of another.
     *
     * @param _source the teams to copy
     * @param _target the board to change
     */
    public static void copy(Scoreboard _source, Scoreboard _target)
    {
        for (Team team : _target.getTeams())
        {
            if (_source.getTeam(team.getName()) == null)
            {
                team.unregister();
            }
        }
        for (Team team : _source.getTeams())
        {
            Team existing = _target.getTeam(team.getName());
            copy(team, existing == null ? _target.registerNewTeam(team.getName()) : existing);
        }
    }

    private static void copy(Team _source, Team _target)
    {
        copyValue(_source, _target, Team::displayName, Team::displayName);
        copyValue(_source, _target, Team::prefix, Team::prefix);
        copyValue(_source, _target, Team::suffix, Team::suffix);
        copyValue(_source, _target, TeamMirror::colorOf, Team::color);
        for (Team.Option option : Team.Option.values())
        {
            copyValue(_source, _target, team -> team.getOption(option), (team, status) -> team.setOption(option, status));
        }
        copyMembers(_source.getEntries(), _target);
    }

    private static <T> void copyValue(Team _source, Team _target, Function<Team, T> _reader, BiConsumer<Team, T> _writer)
    {
        T value = _reader.apply(_source);
        if (!Objects.equals(value, _reader.apply(_target)))
        {
            _writer.accept(_target, value);
        }
    }

    private static NamedTextColor colorOf(Team _team)
    {
        return _team.hasColor() ? NamedTextColor.nearestTo(_team.color()) : null;
    }

    private static void copyMembers(Set<String> _members, Team _target)
    {
        Set<String> current = _target.getEntries();
        current.stream().filter(member -> !_members.contains(member)).toList().forEach(_target::removeEntry);
        _members.stream().filter(member -> !current.contains(member)).forEach(_target::addEntry);
    }
}
