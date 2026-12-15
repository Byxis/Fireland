package fr.byxis.fireland.progression.quest;

/**
 * Where a block is.
 *
 * @param world the name of the world
 * @param x     the position from west to east
 * @param y     the height
 * @param z     the position from north to south
 */
public record BlockPlace(String world, int x, int y, int z)
{
}
