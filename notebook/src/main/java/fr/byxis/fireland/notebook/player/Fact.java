package fr.byxis.fireland.notebook.player;

import fr.byxis.fireland.common.event.Deed;
import java.util.Locale;

/**
 * Something that happened to a player and that can fill the notebook.
 *
 * @param kind what happened
 * @param name what it happened with, such as the name of the region
 */
public record Fact(Kind kind, String name)
{
    /**
     * Name a deed as the files and the database do.
     *
     * @param _deed the deed
     * @return the fact
     */
    public static Fact of(Deed _deed)
    {
        return new Fact(Kind.DEED, _deed.name().toLowerCase(Locale.ROOT).replace('_', '-'));
    }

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
        BLOCK,
        /** The player did something that another module announces. */
        DEED
    }
}
