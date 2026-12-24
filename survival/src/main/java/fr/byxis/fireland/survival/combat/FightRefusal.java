package fr.byxis.fireland.survival.combat;

/**
 * Why a player cannot hurt another one.
 */
public enum FightRefusal
{
    /** One of the two is protected. */
    PROTECTED,
    /** They are in the same faction. */
    ALLIES,
    /** The level of the player who is hurt is too low. */
    VICTIM_LEVEL,
    /** The level of the player who hurts is too low. */
    ATTACKER_LEVEL
}
