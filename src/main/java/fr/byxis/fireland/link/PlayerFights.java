package fr.byxis.fireland.link;

import fr.byxis.fireland.survival.combat.CombatPermission;
import fr.byxis.fireland.survival.combat.Fight;
import java.util.UUID;
import java.util.function.BiPredicate;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.bukkit.entity.Player;

/**
 * Describe a fight to the survival module, with the answers of the levels, the factions and the safe zones.
 */
public class PlayerFights implements CombatPermission
{
    private final ToIntFunction<Player> m_levels;
    private final BiPredicate<UUID, UUID> m_allies;
    private final Predicate<Player> m_sheltered;

    /**
     * Create the link.
     *
     * @param _levels    gives the level of a player
     * @param _allies    tells if two players are in the same faction, whose friendly fire is off
     * @param _sheltered tells if a player is in a safe zone, or protected for a moment
     */
    public PlayerFights(ToIntFunction<Player> _levels, BiPredicate<UUID, UUID> _allies, Predicate<Player> _sheltered)
    {
        this.m_levels = _levels;
        this.m_allies = _allies;
        this.m_sheltered = _sheltered;
    }

    @Override
    public Fight between(Player _attacker, Player _victim)
    {
        return new Fight(m_sheltered.test(_attacker) || m_sheltered.test(_victim),
                m_allies.test(_attacker.getUniqueId(), _victim.getUniqueId()),
                m_levels.applyAsInt(_attacker), m_levels.applyAsInt(_victim));
    }
}
