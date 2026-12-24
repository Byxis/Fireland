package fr.byxis.fireland.hub.landmark;

import org.bukkit.World;
import org.bukkit.block.data.BlockData;

/**
 * The blocks of a world, or of a file that will change it.
 */
@FunctionalInterface
public interface Blocks
{
    /**
     * Get a block.
     *
     * @param _x the place from the west to the east
     * @param _y the height
     * @param _z the place from the north to the south
     * @return the block
     */
    BlockData at(int _x, int _y, int _z);

    /**
     * Read the blocks of a world. Use it on the main thread.
     *
     * @param _world the world
     * @return its blocks, as they are when they are read
     */
    static Blocks of(World _world)
    {
        return (x, y, z) -> _world.getBlockAt(x, y, z).getBlockData();
    }
}
