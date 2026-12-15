package fr.byxis.fireland.survival.thirst;

/**
 * How a player moved during the last two seconds.
 */
public enum Movement
{
    /** The player did not move. */
    STILL,
    /** The player walked. */
    WALKING,
    /** The player ran, swam or climbed, on the ground. */
    RUNNING,
    /** The same, in the air. */
    RUNNING_IN_AIR
}
