package fr.byxis.fireland.analytics.fact;

/**
 * The facts that this module records by itself.
 */
public enum PlayerFactType implements FactType
{
    /** A player took a PhatLoot. The subject is the name of the loot. */
    LOOT_TAKEN,
    /** A player killed another one. */
    KILL,
    /** A player died. The subject is what killed them. */
    DEATH
}
