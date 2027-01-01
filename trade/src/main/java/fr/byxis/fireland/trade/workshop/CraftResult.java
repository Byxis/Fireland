package fr.byxis.fireland.trade.workshop;

/**
 * How an action of the workshop ended.
 */
public enum CraftResult
{
    /** The item is in progress. */
    STARTED,
    /** The player neither knows the recipe nor holds its plan. */
    UNKNOWN_RECIPE,
    /** The player does not have every material. */
    MISSING_MATERIALS,
    /** The player already makes as many items as allowed. */
    NO_ROOM,
    /** The item is not ready, or does not exist. */
    NOT_READY,
    /** The inventory cannot hold the item, which waits. */
    NO_SPACE,
    /** The item was given. */
    TAKEN,
    /** The item broke. The materials are lost. */
    BROKEN,
    /** The recipe was removed during the work, so the materials were given back. */
    REFUNDED,
    /** A token removed time and the risk to break. */
    SPED_UP,
    /** The recipe is now known, and the plan was used. */
    LEARNED,
    /** The player has not made enough items to learn the recipe, or holds no plan. */
    NOT_YET_LEARNED,
    /** The recipe was already known. */
    ALREADY_KNOWN,
    /** The manual was read, and used up. */
    MANUAL_READ
}
