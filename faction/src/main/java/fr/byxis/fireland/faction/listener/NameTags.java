package fr.byxis.fireland.faction.listener;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberJoinedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import fr.byxis.fireland.faction.event.PerkBoughtEvent;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

/**
 * Hide the names above the heads, except between the members of a faction that bought this perk. Each of these factions has
 * its team in the main scoreboard, and every other player is in one team that shows nothing.
 */
public class NameTags implements Listener
{
    private static final String PREFIX = "faction_";
    private static final String NOBODY = "server";

    private final Factions m_factions;
    private final Scoreboard m_scoreboard;

    /**
     * Create the listener.
     *
     * @param _factions   the factions
     * @param _scoreboard the main scoreboard
     */
    public NameTags(Factions _factions, Scoreboard _scoreboard)
    {
        this.m_factions = _factions;
        this.m_scoreboard = _scoreboard;
    }

    /**
     * Remove the teams of the last start, because the scoreboard is saved by the server. Call it once, when the server
     * starts.
     */
    public void clear()
    {
        List.copyOf(m_scoreboard.getTeams()).stream()
                .filter(team -> team.getName().startsWith(PREFIX) || team.getName().equals(NOBODY))
                .forEach(Team::unregister);
    }

    /**
     * Put a player who connects in the right team.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        update(_event.getPlayer());
    }

    /**
     * Show the names to a new member.
     *
     * @param _event the arrival
     */
    @EventHandler
    public void onMemberJoin(MemberJoinedEvent _event)
    {
        update(_event.getPlayerId());
    }

    /**
     * Hide the names from a player who has no faction any more.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onMemberLeave(MemberLeftEvent _event)
    {
        update(_event.getPlayerId());
    }

    /**
     * Show the names to every member as soon as the perk is bought.
     *
     * @param _event the purchase
     */
    @EventHandler
    public void onPerk(PerkBoughtEvent _event)
    {
        if (_event.getPerk() == Perk.NAMES)
        {
            _event.getFaction().members().keySet().forEach(this::update);
        }
    }

    /**
     * Change the color of the names.
     *
     * @param _event the change
     */
    @EventHandler
    public void onChange(FactionChangedEvent _event)
    {
        Faction faction = _event.getFaction();
        Optional.ofNullable(m_scoreboard.getTeam(teamOf(faction)))
                .ifPresent(team -> team.color(faction.color().text()));
    }

    /**
     * Remove the team of a faction that no longer exists.
     *
     * @param _event the end
     */
    @EventHandler
    public void onDisband(FactionDisbandedEvent _event)
    {
        Optional.ofNullable(m_scoreboard.getTeam(teamOf(_event.getFaction()))).ifPresent(Team::unregister);
    }

    private void update(UUID _player)
    {
        Optional.ofNullable(Bukkit.getPlayer(_player)).ifPresent(this::update);
    }

    private void update(Player _player)
    {
        m_factions.factionOf(_player.getUniqueId()).filter(faction -> faction.owns(Perk.NAMES))
                .map(this::findOrCreate)
                .orElseGet(() -> findOrCreate(NOBODY, Team.OptionStatus.NEVER))
                .addEntry(_player.getName());
    }

    private Team findOrCreate(Faction _faction)
    {
        Team team = findOrCreate(teamOf(_faction), Team.OptionStatus.FOR_OTHER_TEAMS);
        team.color(_faction.color().text());
        return team;
    }

    private Team findOrCreate(String _name, Team.OptionStatus _names)
    {
        Team team = m_scoreboard.getTeam(_name);
        if (team == null)
        {
            team = m_scoreboard.registerNewTeam(_name);
            team.setOption(Team.Option.NAME_TAG_VISIBILITY, _names);
            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
        }
        return team;
    }

    private static String teamOf(Faction _faction)
    {
        return PREFIX + _faction.id();
    }
}
