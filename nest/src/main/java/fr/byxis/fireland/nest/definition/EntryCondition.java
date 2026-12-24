package fr.byxis.fireland.nest.definition;

/**
 * What a player needs to enter a nest, besides a faction and the permission.
 */
public sealed interface EntryCondition
{
    /**
     * Get who has to fulfil it.
     *
     * @return the leader alone, or every member
     */
    Audience who();

    /** Who a condition is for. */
    enum Audience
    {
        /** The player who enters first. */
        LEADER,
        /** Every member of the group, the leader included. */
        ALL
    }

    /**
     * A level of Fireland.
     *
     * @param minimum the lowest accepted level
     * @param who     who needs it
     */
    record Level(int minimum, Audience who) implements EntryCondition
    {
    }

    /**
     * An item in the inventory. It is checked, not taken.
     *
     * @param item the identifier in the catalog, or the name of a material of Minecraft
     * @param who  who needs it
     */
    record Item(String item, Audience who) implements EntryCondition
    {
    }
}
