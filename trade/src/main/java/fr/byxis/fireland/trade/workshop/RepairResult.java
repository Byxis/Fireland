package fr.byxis.fireland.trade.workshop;

/**
 * What happened when a player asked for the repair of their weapons.
 */
public enum RepairResult
{
    /** The weapons are repaired and the scraps taken. */
    REPAIRED,
    /** The player carries no weapon. */
    NO_WEAPON,
    /** The player does not carry enough scraps. */
    MISSING_SCRAP,
    /** The weapons cannot be repaired now, so nothing was taken. */
    UNAVAILABLE
}
