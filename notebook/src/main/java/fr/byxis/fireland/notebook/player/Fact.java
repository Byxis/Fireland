package fr.byxis.fireland.notebook.player;

/**
 * Something that happened to a player and that can fill the notebook.
 *
 * @param kind what happened
 * @param name what it happened with, such as the name of the region
 */
public record Fact(Kind kind, String name)
{
    /**
     * What can happen. The names are in the database, so they never change.
     */
    public enum Kind
    {
        /** The player killed a creature of MythicMobs. */
        CREATURE,
        /** The player entered a region of WorldGuard. */
        REGION,
        /** The player entered a world. */
        WORLD,
        /** The player read a note that has a name. */
        NOTE,
        /** The player won a nest. */
        NEST,
        /** The player started an expedition in a nest. */
        NEST_STARTED,
        /** The player received an effect, which is how the game shows the thirst or an infection. */
        EFFECT,
        /** The player clicked on a kind of block. */
        BLOCK
    }
}
