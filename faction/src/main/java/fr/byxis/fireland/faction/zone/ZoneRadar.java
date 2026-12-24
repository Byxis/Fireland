package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Perk;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.ToIntFunction;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Finds who is around a zone, and who can capture it.
 */
class ZoneRadar
{
    private final Factions m_factions;
    private final ToIntFunction<Player> m_levels;
    private final ZoneSettings m_settings;

    /**
     * Create the radar.
     *
     * @param _factions the factions
     * @param _levels   gives the level of a player
     * @param _settings the level that is needed, and how far the zone is seen
     */
    ZoneRadar(Factions _factions, ToIntFunction<Player> _levels, ZoneSettings _settings)
    {
        this.m_factions = _factions;
        this.m_levels = _levels;
        this.m_settings = _settings;
    }

    /**
     * Look at the players of a zone.
     *
     * @param _zone the zone
     * @return who is there now
     */
    ZonePresence scan(Zone _zone)
    {
        ZonePresence found = new ZonePresence(new HashSet<>(), new HashSet<>(), new HashMap<>(), new HashMap<>());
        for (Player player : Bukkit.getOnlinePlayers())
        {
            if (_zone.isNear(player.getLocation(), m_settings.nearBlocks()))
            {
                found.near().add(player);
                factionOf(player).ifPresent(faction -> place(found, _zone, player, faction));
            }
        }
        return found;
    }

    private Optional<Faction> factionOf(Player _player)
    {
        boolean isPlaying = !_player.isDead() && !_player.getGameMode().isInvulnerable();
        return m_factions.factionOf(_player.getUniqueId()).filter(faction -> isPlaying && faction.owns(Perk.ZONE_CAPTURE));
    }

    private void place(ZonePresence _found, Zone _zone, Player _player, Faction _faction)
    {
        boolean isInside = _zone.contains(_player.getLocation());
        if (m_levels.applyAsInt(_player) >= m_settings.playerLevel())
        {
            add(_found.supporting(), _faction, _player);
            if (isInside)
            {
                add(_found.inside(), _faction, _player);
            }
        }
        else if (isInside)
        {
            _found.beginners().add(_player);
        }
    }

    private static void add(Map<Integer, Set<UUID>> _players, Faction _faction, Player _player)
    {
        _players.computeIfAbsent(_faction.id(), number -> new HashSet<>()).add(_player.getUniqueId());
    }
}
