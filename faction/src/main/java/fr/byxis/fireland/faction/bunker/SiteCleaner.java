package fr.byxis.fireland.faction.bunker;

import java.util.function.Predicate;
import java.util.stream.Stream;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Hanging;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;

/**
 * Removes the entities of a bunker. A schematic replaces the blocks, but it only adds its entities to the ones that are there.
 */
final class SiteCleaner
{
    private static final int CHUNK_BITS = 4;

    private SiteCleaner()
    {
    }

    /**
     * Remove what a schematic brings again, such as the frames and the armor stands. The items on the ground stay, because they
     * belong to the players.
     *
     * @param _world the world of the bunkers
     * @param _site  where the bunker stands
     */
    static void removeDecoration(World _world, BoundingBox _site)
    {
        remove(_world, _site, entity -> entity instanceof Hanging || entity instanceof ArmorStand || entity instanceof Display);
    }

    /**
     * Remove everything but the players, so the next faction finds nothing.
     *
     * @param _world the world of the bunkers
     * @param _site  where the bunker stood
     */
    static void removeEverything(World _world, BoundingBox _site)
    {
        remove(_world, _site, entity -> !(entity instanceof Player));
    }

    private static void remove(World _world, BoundingBox _site, Predicate<Entity> _isRemoved)
    {
        int lastX = (int) Math.floor(_site.getMaxX()) >> CHUNK_BITS;
        int lastZ = (int) Math.floor(_site.getMaxZ()) >> CHUNK_BITS;
        for (int x = (int) Math.floor(_site.getMinX()) >> CHUNK_BITS; x <= lastX; x++)
        {
            for (int z = (int) Math.floor(_site.getMinZ()) >> CHUNK_BITS; z <= lastZ; z++)
            {
                Stream.of(_world.getChunkAt(x, z).getEntities()).filter(_isRemoved)
                        .filter(entity -> _site.contains(entity.getLocation().toVector())).forEach(Entity::remove);
            }
        }
    }
}
