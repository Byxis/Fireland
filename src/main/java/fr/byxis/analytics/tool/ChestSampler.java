package fr.byxis.analytics.tool;

import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;

/**
 * Invent chest openings on real chests, to try a heatmap without waiting for players.
 * The openings exist only in memory: nothing is recorded in the analytics.
 */
public class ChestSampler
{
    private static final Set<Material> CHESTS = EnumSet.of(Material.CHEST, Material.TRAPPED_CHEST, Material.BARREL);

    /**
     * Find the chests, trapped chests and barrels around a location, whatever their height.
     * Only the loaded chunks are searched. Must be called on the main thread.
     *
     * @param _center the centre of the search, in a loaded world
     * @param _radius the horizontal search distance in blocks
     * @return the location of each chest
     */
    public List<Location> findChests(Location _center, int _radius)
    {
        List<Location> chests = new ArrayList<>();
        for (Chunk chunk : _center.getWorld().getLoadedChunks())
        {
            for (BlockState chest : chunk.getTileEntities(block -> isChestNear(block, _center, _radius), false))
            {
                chests.add(chest.getLocation());
            }
        }
        return chests;
    }

    private static boolean isChestNear(Block _block, Location _center, int _radius)
    {
        long distanceX = _block.getX() - _center.getBlockX();
        long distanceZ = _block.getZ() - _center.getBlockZ();
        return distanceX * distanceX + distanceZ * distanceZ <= (long) _radius * _radius
                && CHESTS.contains(_block.getType());
    }

    /**
     * Invent openings on chests picked at random. The same chest can be picked several times.
     *
     * @param _chests the chests to pick from, at least one
     * @param _count  the number of openings
     * @param _uuid   the player the openings are attributed to
     * @return the invented openings
     */
    public List<LogEntry> inventOpenings(List<Location> _chests, int _count, UUID _uuid)
    {
        Timestamp now = new Timestamp(System.currentTimeMillis());
        return ThreadLocalRandom.current()
                .ints(_count, 0, _chests.size())
                .mapToObj(index -> new LogEntry(_uuid, _chests.get(index), LogType.UNKNOWN_LOOT, now))
                .toList();
    }
}
