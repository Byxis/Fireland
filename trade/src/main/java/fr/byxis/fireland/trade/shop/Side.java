package fr.byxis.fireland.trade.shop;

/**
 * The nation that a shop belongs to. Its players pay less there, and the players of the other nation pay more.
 */
public enum Side
{
    /** A shop of nobody: the price is the same for everyone. */
    NEUTRAL,
    /** A shop of the State. */
    STATE,
    /** A shop of the Outcasts. */
    OUTCASTS
}
