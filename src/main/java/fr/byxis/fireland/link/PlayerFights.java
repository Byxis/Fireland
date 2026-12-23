package fr.byxis.fireland.link;

import fr.byxis.fireland.HashMapManager;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.survival.combat.CombatPermission;
import fr.byxis.fireland.survival.combat.Fight;
import fr.byxis.fireland.utilities.WGUtilities;
import org.bukkit.entity.Player;

/**
 * Describe a fight to the survival module, with the answers of the levels, the factions and the safe zones.
 */
public class PlayerFights implements CombatPermission
{
    private static final String SAFE_ZONE = "safe-zone_";

    private final Levels m_levels;
    private final HashMapManager m_factions;

    /**
     * Create the link.
     *
     * @param _levels   the levels of the players
     * @param _factions knows the faction of each player whose faction turned its friendly fire off
     */
    public PlayerFights(Levels _levels, HashMapManager _factions)
    {
        this.m_levels = _levels;
        this.m_factions = _factions;
    }

    @Override
    public Fight between(Player _attacker, Player _victim)
    {
        return new Fight(isProtected(_attacker) || isProtected(_victim), areAllies(_attacker, _victim),
                m_levels.levelOf(_attacker), m_levels.levelOf(_victim));
    }

    private static boolean isProtected(Player _player)
    {
        return _player.isInvulnerable() || WGUtilities.isWithinRegion(_player, SAFE_ZONE);
    }

    private boolean areAllies(Player _attacker, Player _victim)
    {
        String faction = m_factions.getFactionMap().get(_attacker.getUniqueId());
        return faction != null && faction.equals(m_factions.getFactionMap().get(_victim.getUniqueId()));
    }
}
