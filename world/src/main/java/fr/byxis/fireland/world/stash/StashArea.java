package fr.byxis.fireland.world.stash;

/**
 * Where the stashes of a world appear.
 *
 * @param count  how many there are at the same time
 * @param radius how far from the center of the world they can be, in blocks on each axis
 */
public record StashArea(int count, int radius)
{
}
