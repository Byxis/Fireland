package fr.byxis.fireland.survival.combat;

import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Decide if a hit goes on, and tell the attacker why it does not.
 */
public class FightReferee
{
    private final FightRules m_rules;
    private final CombatPermission m_permission;
    private final RefusalNotices m_notices;

    /**
     * Create the referee.
     *
     * @param _rules      the rules
     * @param _permission describes two players who fight
     * @param _notices    tells why a fight is refused
     */
    public FightReferee(FightRules _rules, CombatPermission _permission, RefusalNotices _notices)
    {
        this.m_rules = _rules;
        this.m_permission = _permission;
        this.m_notices = _notices;
    }

    /**
     * Tell if a hit has to be stopped. Only a hit between two different players can be.
     *
     * @param _attacker who hurts, or null if nobody does
     * @param _victim   who is hurt
     * @return whether the rules refuse this fight
     */
    public boolean refuses(@Nullable Entity _attacker, Entity _victim)
    {
        if (!(_attacker instanceof Player attacker) || !(_victim instanceof Player victim) || attacker.equals(victim))
        {
            return false;
        }
        return m_rules.refusalOf(m_permission.between(attacker, victim))
                .map(refusal ->
                {
                    m_notices.tell(attacker, refusal);
                    return true;
                })
                .orElse(false);
    }

    /**
     * Forget a player who leaves.
     *
     * @param _player the player
     */
    public void forget(Player _player)
    {
        m_notices.forget(_player);
    }
}
