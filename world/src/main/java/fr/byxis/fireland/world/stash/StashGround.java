package fr.byxis.fireland.world.stash;

import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;

/**
 * Finds the natural places where a stash can be hidden.
 */
public class StashGround
{
    /** How many blocks are checked on each side of the stash. */
    static final int MARGIN = 2;

    private static final int LARGEST_STEP = 1;

    private final Set<Material> m_ground;
    private final Predicate<Location> m_isForbidden;

    /**
     * Create the rules.
     *
     * @param _ground      the natural blocks
     * @param _isForbidden tells if a location is refused, such as in a safe zone
     */
    public StashGround(Set<Material> _ground, Predicate<Location> _isForbidden)
    {
        this.m_ground = Set.copyOf(_ground);
        this.m_isForbidden = _isForbidden;
    }

    /**
     * Check a column of the world, whose chunk is loaded with the blocks around it.
     *
     * @param _world the world
     * @param _x     the position from west to east
     * @param _z     the position from north to south
     * @return the place on the ground, or empty if a stash cannot be there, or if a plant would hide it
     */
    public Optional<StashPlace> at(World _world, int _x, int _z)
    {
        Block center = surface(_world, _x, _z);
        if (!center.getRelative(BlockFace.UP).isEmpty() || !isNaturalAround(center)
                || m_isForbidden.test(center.getLocation()))
        {
            return Optional.empty();
        }
        return Optional.of(StashPlace.of(center));
    }

    private boolean isNaturalAround(Block _center)
    {
        for (int x = -MARGIN; x <= MARGIN; x++)
        {
            for (int z = -MARGIN; z <= MARGIN; z++)
            {
                Block block = surface(_center.getWorld(), _center.getX() + x, _center.getZ() + z);
                if (!m_ground.contains(block.getType()) || Math.abs(block.getY() - _center.getY()) > LARGEST_STEP)
                {
                    return false;
                }
            }
        }
        return true;
    }

    private static Block surface(World _world, int _x, int _z)
    {
        return _world.getHighestBlockAt(_x, _z, HeightMap.MOTION_BLOCKING_NO_LEAVES);
    }
}
