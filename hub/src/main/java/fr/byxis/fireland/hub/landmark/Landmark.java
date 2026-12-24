package fr.byxis.fireland.hub.landmark;

import java.util.function.Predicate;

/**
 * Something of the game that needs some blocks to stay as they are.
 *
 * @param kind what it is
 * @param name its name, which can be empty
 * @param x    the place from the west to the east
 * @param y    the height
 * @param z    the place from the north to the south
 * @param need tells if the blocks are right for it
 */
public record Landmark(LandmarkKind kind, String name, int x, int y, int z, Predicate<Blocks> need)
{
    /**
     * Tell if a change of the map breaks it. What is already broken is not a new problem.
     *
     * @param _now  the blocks of today
     * @param _next the blocks after the change
     * @return whether it works today and not after
     */
    public boolean isBrokenBy(Blocks _now, Blocks _next)
    {
        return !need.test(_next) && need.test(_now);
    }
}
