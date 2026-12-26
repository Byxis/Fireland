package fr.byxis.fireland.hub.map;

import java.util.ArrayList;
import java.util.List;

/**
 * A rectangle of the map, seen from above. It goes from the bottom to the top of the world, so a roof or a cave is never
 * forgotten.
 *
 * @param minX the first block to the west
 * @param minZ the first block to the north
 * @param maxX the last block to the east
 * @param maxZ the last block to the south
 */
public record Area(int minX, int minZ, int maxX, int maxZ)
{
    private static final int CHUNK_BITS = 4;

    /**
     * Check the order of the corners.
     */
    public Area
    {
        if (minX > maxX || minZ > maxZ)
        {
            throw new IllegalArgumentException("The corners are not in order");
        }
    }

    /**
     * Get the size from the west to the east.
     *
     * @return the blocks
     */
    public int width()
    {
        return maxX - minX + 1;
    }

    /**
     * Get the size from the north to the south.
     *
     * @return the blocks
     */
    public int length()
    {
        return maxZ - minZ + 1;
    }

    /**
     * Tell if a column of blocks is inside.
     *
     * @param _x the place from the west to the east
     * @param _z the place from the north to the south
     * @return whether it is inside
     */
    public boolean contains(int _x, int _z)
    {
        return _x >= minX && _x <= maxX && _z >= minZ && _z <= maxZ;
    }

    /**
     * Tell if another area has a block in common.
     *
     * @param _other the other area
     * @return whether they overlap
     */
    public boolean overlaps(Area _other)
    {
        return minX <= _other.maxX && maxX >= _other.minX && minZ <= _other.maxZ && maxZ >= _other.minZ;
    }

    /**
     * Get a larger area around this one.
     *
     * @param _margin the blocks to add on each side
     * @return the area
     */
    public Area grow(int _margin)
    {
        return new Area(minX - _margin, minZ - _margin, maxX + _margin, maxZ + _margin);
    }

    /**
     * Cut the area along the chunks.
     *
     * @return the part of each chunk
     */
    public List<Area> cutByChunk()
    {
        List<Area> parts = new ArrayList<>();
        for (int x = chunkOf(minX); x <= chunkOf(maxX); x++)
        {
            for (int z = chunkOf(minZ); z <= chunkOf(maxZ); z++)
            {
                parts.add(new Area(Math.max(minX, x << CHUNK_BITS), Math.max(minZ, z << CHUNK_BITS),
                        Math.min(maxX, (x + 1 << CHUNK_BITS) - 1), Math.min(maxZ, (z + 1 << CHUNK_BITS) - 1)));
            }
        }
        return parts;
    }

    /**
     * Get the chunk of a block.
     *
     * @param _block the place of the block, on one axis
     * @return the place of its chunk
     */
    static int chunkOf(int _block)
    {
        return _block >> CHUNK_BITS;
    }
}
