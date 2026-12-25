package fr.byxis.fireland.survival.stealth;

/**
 * An action that keeps a player visible for a moment after it.
 */
public enum Trace
{
    /** The player changed place. */
    MOVE,
    /** The player ate or drank. */
    MEAL,
    /** The player fired, or made another loud noise. */
    SHOT
}
