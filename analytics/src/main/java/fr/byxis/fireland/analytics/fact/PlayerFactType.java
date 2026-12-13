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
    DEATH,
    /** A player killed creatures. The subject is their kind, and the amount is how many in the last minutes. */
    CREATURE_KILLED,
    /** A player left the server. The amount is how many minutes they were connected. */
    SESSION
}
