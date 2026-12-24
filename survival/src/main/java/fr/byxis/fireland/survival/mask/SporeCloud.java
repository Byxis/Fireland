package fr.byxis.fireland.survival.mask;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;

/**
 * The spores that fall from the blossoms, up to 10 blocks around and 20 blocks below. A closed roof stops them.
 */
public class SporeCloud
{
    private static final int RADIUS = 10;
    private static final int HEIGHT = 20;
    private static final int HEAD = 2;

    private final BlockData m_blossom = Material.SPORE_BLOSSOM.createBlockData();

    /**
     * Tell if someone breathes spores. Only the chunks that contain a blossom are searched.
     *
     * @param _feet where the player stands
     * @return false far from any blossom, or under a roof without hole above the head
     */
    public boolean contains(Location _feet)
    {
        World world = _feet.getWorld();
        int x = _feet.getBlockX();
        int z = _feet.getBlockZ();
        for (int chunkX = x - RADIUS >> 4; chunkX <= x + RADIUS >> 4; chunkX++)
        {
            for (int chunkZ = z - RADIUS >> 4; chunkZ <= z + RADIUS >> 4; chunkZ++)
            {
                if (world.isChunkLoaded(chunkX, chunkZ))
                {
                    Chunk chunk = world.getChunkAt(chunkX, chunkZ);
                    if (chunk.contains(m_blossom) && hasBlossom(chunk, _feet, roofAbove(_feet)))
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean hasBlossom(Chunk _chunk, Location _feet, int _height)
    {
        int west = Math.max(_feet.getBlockX() - RADIUS, _chunk.getX() << 4);
        int east = Math.min(_feet.getBlockX() + RADIUS, (_chunk.getX() << 4) + 15);
        int north = Math.max(_feet.getBlockZ() - RADIUS, _chunk.getZ() << 4);
        int south = Math.min(_feet.getBlockZ() + RADIUS, (_chunk.getZ() << 4) + 15);
        for (int y = _feet.getBlockY(); y < _feet.getBlockY() + _height; y++)
        {
            for (int x = west; x <= east; x++)
            {
                for (int z = north; z <= south; z++)
                {
                    if (_chunk.getWorld().getBlockAt(x, y, z).getType() == Material.SPORE_BLOSSOM)
                    {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    /**
     * Find how high the spores can come from.
     *
     * @param _feet where the player stands
     * @return the height of the first block above the head if the roof around it is closed, or the whole height
     */
    private static int roofAbove(Location _feet)
    {
        for (int height = HEAD; height <= HEIGHT; height++)
        {
            if (!isAir(_feet, 0, height, 0))
            {
                return isClosed(_feet, height) ? height : HEIGHT + 1;
            }
        }
        return HEIGHT + 1;
    }

    private static boolean isClosed(Location _feet, int _height)
    {
        for (int x = -1; x <= 1; x++)
        {
            for (int z = -1; z <= 1; z++)
            {
                if (isAir(_feet, x, _height, z))
                {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isAir(Location _feet, int _x, int _y, int _z)
    {
        return _feet.getWorld().getBlockAt(_feet.getBlockX() + _x, _feet.getBlockY() + _y, _feet.getBlockZ() + _z)
                .getType().isAir();
    }
}
