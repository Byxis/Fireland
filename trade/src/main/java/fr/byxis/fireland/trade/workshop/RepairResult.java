package fr.byxis.fireland.trade.workshop;

/**
 * What happened when a player asked for the repair of a weapon.
 */
public enum RepairResult
{
    /** The weapon is repaired and the scraps taken. */
    REPAIRED,
    /** The weapon is not the one that was shown any more, so nothing was taken. */
    CHANGED,
    /** The player does not carry enough scraps. */
    MISSING_SCRAP
}
