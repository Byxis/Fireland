package fr.byxis.fireland.hub.nametag;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Copy the teams of a scoreboard to the board of a player, because the game only reads the teams of the board that a player
 * sees. Only the differences are written, so nothing is sent when nothing changed.
 */
public final class TeamMirror
{
    private static final String NEAR = "~near";

    private TeamMirror()
    {
    }

    /**
     * Make the teams of a board the same as the ones of another, except for the players whose name must be read: each of them
     * is in a twin of their team, which shows the names to everyone.
     *
     * @param _source the teams to copy
     * @param _target the board to change
     * @param _shown  the names that the reader of the board must see
     */
    public static void copy(Scoreboard _source, Scoreboard _target, Set<String> _shown)
    {
        Map<String, Copy> copies = new HashMap<>();
        for (Team team : _source.getTeams())
        {
            Set<String> members = new HashSet<>(team.getEntries());
            Team.OptionStatus names = team.getOption(Team.Option.NAME_TAG_VISIBILITY);
            Set<String> near = names == Team.OptionStatus.ALWAYS ? Set.of()
                    : members.stream().filter(_shown::contains).collect(Collectors.toSet());
            members.removeAll(near);
            copies.put(team.getName(), new Copy(team, names, members));
            if (!near.isEmpty())
            {
                copies.put(team.getName() + NEAR, new Copy(team, Team.OptionStatus.ALWAYS, near));
            }
        }
        List.copyOf(_target.getTeams()).stream().filter(team -> !copies.containsKey(team.getName()))
                .forEach(Team::unregister);
        copies.forEach((name, copy) ->
        {
            Team existing = _target.getTeam(name);
            write(copy, existing == null ? _target.registerNewTeam(name) : existing);
        });
    }

    private static void write(Copy _copy, Team _target)
    {
        Team source = _copy.source();
        copyValue(source, _target, Team::displayName, Team::displayName);
        copyValue(source, _target, Team::prefix, Team::prefix);
        copyValue(source, _target, Team::suffix, Team::suffix);
        copyValue(source, _target, TeamMirror::colorOf, Team::color);
        for (Team.Option option : Team.Option.values())
        {
            Team.OptionStatus status = option == Team.Option.NAME_TAG_VISIBILITY ? _copy.names() : source.getOption(option);
            if (_target.getOption(option) != status)
            {
                _target.setOption(option, status);
            }
        }
        copyMembers(_copy.members(), _target);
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

    private record Copy(Team source, Team.OptionStatus names, Set<String> members)
    {
    }
}
