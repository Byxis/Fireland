package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.regions.CuboidRegion;
import java.util.List;
import java.util.stream.IntStream;
import org.bukkit.Location;
import org.bukkit.World;

/**
 * A part of one chunk that is small enough to be read or written in one tick.
 *
 * @param part   the blocks seen from above
 * @param bottom the lowest block
 * @param top    the first height above
 */
record Slice(Area part, int bottom, int top)
{
    private static final int HEIGHT = 128;

    /**
     * Cut a place of a world.
     *
     * @param _world the world
     * @param _area  the place
     * @return the slices, one chunk after the other
     */
    static List<Slice> cut(World _world, Area _area)
    {
        int top = _world.getMaxHeight();
        return _area.cutByChunk().stream().flatMap(part ->
                IntStream.iterate(_world.getMinHeight(), bottom -> bottom < top, bottom -> bottom + HEIGHT)
                        .mapToObj(bottom -> new Slice(part, bottom, Math.min(bottom + HEIGHT, top)))).toList();
    }

    /**
     * Get the whole height of a place.
     *
     * @param _world the world
     * @param _area  the place
     * @return the slice, which can be much larger than a chunk
     */
    static Slice whole(World _world, Area _area)
    {
        return new Slice(_area, _world.getMinHeight(), _world.getMaxHeight());
    }

    /**
     * Get the same blocks for WorldEdit.
     *
     * @param _world the world
     * @return the region
     */
    CuboidRegion region(World _world)
    {
        return new CuboidRegion(BukkitAdapter.adapt(_world), BlockVector3.at(part.minX(), bottom, part.minZ()),
                BlockVector3.at(part.maxX(), top - 1, part.maxZ()));
    }

    /**
     * Tell if a place is inside.
     *
     * @param _place the place
     * @return whether it is inside
     */
    boolean contains(Location _place)
    {
        return part.contains(_place.getBlockX(), _place.getBlockZ()) && _place.getBlockY() >= bottom && _place.getBlockY() < top;
    }

    /**
     * Tell if a block is the first one of its biome in this slice. A biome fills a cube, so the other blocks have the same.
     *
     * @param _x    the place from the west to the east
     * @param _y    the height
     * @param _z    the place from the north to the south
     * @param _size the side of the cube
     * @return whether the biome is read there
     */
    boolean isFirstOfBiome(int _x, int _y, int _z, int _size)
    {
        return Math.floorMod(_y, _size) == 0 && (_x == part.minX() || Math.floorMod(_x, _size) == 0)
                && (_z == part.minZ() || Math.floorMod(_z, _size) == 0);
    }

    /**
     * Keep only some heights.
     *
     * @param _bottom the lowest block
     * @param _top    the first height above
     * @return the part that is common to both
     */
    Slice between(int _bottom, int _top)
    {
        return new Slice(part, Math.max(bottom, _bottom), Math.min(top, _top));
    }
}
