package fr.byxis.fireland.survival.combat;

/**
 * What the rules need to know when a player hurts another one.
 *
 * @param isProtected   whether one of the two is in a safe zone, or protected for a moment
 * @param areAllies     whether they are in the same faction and cannot hurt each other
 * @param attackerLevel the level of the player who hurts
 * @param victimLevel   the level of the player who is hurt
 */
public record Fight(boolean isProtected, boolean areAllies, int attackerLevel, int victimLevel)
{
}
