package fr.byxis.fireland.hub.map;

import org.bukkit.ChunkSnapshot;

/**
 * What an update of a zone would change.
 *
 * @param inside the blocks of the zone that are not the same on the real map
 * @param around the blocks near the zone that are not the same, and that the update would forget
 */
public record ZoneDifference(long inside, long around)
{
    private static final int SECTION = 16;
    private static final int IN_CHUNK = 15;

    /** Two places that are the same. */
    public static final ZoneDifference NONE = new ZoneDifference(0, 0);

    /**
     * Compare a part of two chunks. This does not need the main thread.
     *
     * @param _build  the chunk of the builders
     * @param _map    the same chunk of the real map
     * @param _bottom the lowest block of both worlds
     * @param _top    the first height above both worlds
     * @param _part   the blocks to compare, all in this chunk
     * @param _zone   the limits of the zone
     * @return the difference
     */
    static ZoneDifference between(ChunkSnapshot _build, ChunkSnapshot _map, int _bottom, int _top, Area _part, Area _zone)
    {
        long inside = 0;
        long around = 0;
        for (int section = _bottom; section < _top; section += SECTION)
        {
            int index = (section - _bottom) / SECTION;
            if (_build.isSectionEmpty(index) && _map.isSectionEmpty(index))
            {
                continue;
            }
            for (int x = _part.minX(); x <= _part.maxX(); x++)
            {
                for (int z = _part.minZ(); z <= _part.maxZ(); z++)
                {
                    int changed = countColumn(_build, _map, section, x & IN_CHUNK, z & IN_CHUNK);
                    if (_zone.contains(x, z))
                    {
                        inside += changed;
                    }
                    else
                    {
                        around += changed;
                    }
                }
            }
        }
        return new ZoneDifference(inside, around);
    }

    private static int countColumn(ChunkSnapshot _build, ChunkSnapshot _map, int _section, int _x, int _z)
    {
        int changed = 0;
        for (int y = _section; y < _section + SECTION; y++)
        {
            if (!_build.getBlockData(_x, y, _z).equals(_map.getBlockData(_x, y, _z)))
            {
                changed++;
            }
        }
        return changed;
    }

    /**
     * Add what was found in another part.
     *
     * @param _other the other part
     * @return both
     */
    public ZoneDifference plus(ZoneDifference _other)
    {
        return new ZoneDifference(inside + _other.inside, around + _other.around);
    }
}
