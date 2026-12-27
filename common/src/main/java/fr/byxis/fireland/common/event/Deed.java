package fr.byxis.fireland.common.event;

/**
 * Something that a player does or lives, which other modules may want to remember. The database keeps the names, so they never change.
 */
public enum Deed
{
    /** An infected noticed the player while they were sprinting. */
    RAN_NEAR_INFECTED,
    /** An infected looked at the player while they were walking. */
    WALKED_NEAR_INFECTED,
    /** An infected looked at the player while they were sneaking. */
    SNEAKED_NEAR_INFECTED,
    /** The player fired a shot without a silencer. */
    FIRED_SHOT,
    /** The player fired a silenced shot. */
    FIRED_SILENCED_SHOT,
    /** The thirst of the player reached zero. */
    PARCHED,
    /** The player drank clean water. */
    DRANK_CLEAN_WATER,
    /** The player drank dirty water. */
    DRANK_DIRTY_WATER,
    /** The player died of their infection. */
    DIED_OF_INFECTION,
    /** The player received an antidote. */
    USED_ANTIDOTE,
    /** The player received morphine. */
    USED_MORPHINE,
    /** Leaves or wheat softened a fall of the player. */
    SOFTENED_FALL,
    /** A reader refused the player because of their level. */
    REFUSED_FOR_LEVEL,
    /** A pass opened a door for the player. */
    OPENED_WITH_PASS,
    /** The player took what a machine of a bunker made. */
    TOOK_BUNKER_PRODUCT,
    /** The player started an expedition in a nest. */
    STARTED_EXPEDITION
}
