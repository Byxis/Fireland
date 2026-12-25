package fr.byxis.fireland.world.stash;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;

/**
 * Where a stash is on the map: the block of the ground that hides it.
 *
 * @param world the name of the world
 * @param x     the position from west to east
 * @param y     the height
 * @param z     the position from north to south
 */
public record StashPlace(String world, int x, int y, int z)
{
    /**
     * Get the place of a block.
     *
     * @param _block the block of the ground
     * @return its place
     */
    public static StashPlace of(Block _block)
    {
        return new StashPlace(_block.getWorld().getName(), _block.getX(), _block.getY(), _block.getZ());
    }

    /**
     * Get the middle of the top of the block.
     *
     * @param _world the world of the stash
     * @return the location
     */
    Location top(World _world)
    {
        return new Location(_world, x + 0.5, y + 1, z + 0.5);
    }

    /**
     * Tell if a click on a block is a click on the cross, which is a little larger than its block.
     *
     * @param _clicked the place of the clicked block
     * @return whether the block is this one, or touches it
     */
    public boolean isReachedFrom(StashPlace _clicked)
    {
        return world.equals(_clicked.world) && Math.abs(x - _clicked.x) <= 1 && Math.abs(y - _clicked.y) <= 1
                && Math.abs(z - _clicked.z) <= 1;
    }

    /**
     * Measure the distance to another place of the same world, without the height.
     *
     * @param _x the position from west to east
     * @param _z the position from north to south
     * @return the distance, in blocks
     */
    public double distanceTo(double _x, double _z)
    {
        return Math.hypot(x - _x, z - _z);
    }
}
