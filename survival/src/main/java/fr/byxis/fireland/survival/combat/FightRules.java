package fr.byxis.fireland.survival.combat;

import java.util.Optional;

/**
 * The only place that says whether two players can fight.
 *
 * @param minimumLevel the level that both players need
 */
public record FightRules(int minimumLevel)
{
    /**
     * Tell why a player cannot hurt another one.
     *
     * @param _fight the two players
     * @return the reason, or nothing if they can fight
     */
    public Optional<FightRefusal> refusalOf(Fight _fight)
    {
        if (_fight.isProtected())
        {
            return Optional.of(FightRefusal.PROTECTED);
        }
        if (_fight.areAllies())
        {
            return Optional.of(FightRefusal.ALLIES);
        }
        if (_fight.victimLevel() < minimumLevel)
        {
            return Optional.of(FightRefusal.VICTIM_LEVEL);
        }
        return _fight.attackerLevel() < minimumLevel ? Optional.of(FightRefusal.ATTACKER_LEVEL) : Optional.empty();
    }
}
