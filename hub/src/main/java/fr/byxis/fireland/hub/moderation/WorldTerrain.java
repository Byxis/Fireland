package fr.byxis.fireland.hub.moderation;

import java.util.Optional;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Reads the blocks of the worlds of the server.
 */
public class WorldTerrain implements Terrain
{
    private static final Vector DOWN = new Vector(0, -1, 0);
    /** A ray that starts exactly on a surface gives a place inside the block. */
    private static final double RAY_MARGIN = 0.01;

    @Override
    public Optional<Location> findGround(Location _from)
    {
        World world = _from.getWorld();
        double height = _from.getY() - world.getMinHeight();
        RayTraceResult hit = height <= 0 ? null
                : world.rayTraceBlocks(_from.clone().add(0, RAY_MARGIN, 0), DOWN, height, FluidCollisionMode.ALWAYS, true);
        if (hit == null || hit.getHitBlock() == null || hit.getHitBlock().getType() == Material.LAVA)
        {
            return Optional.empty();
        }
        Location ground = _from.clone();
        ground.setY(hit.getHitPosition().getY());
        return Optional.of(ground);
    }

    @Override
    public boolean isBlocked(Player _player, Location _place)
    {
        _place.getChunk();
        BoundingBox body = _player.getBoundingBox().shift(_place.toVector().subtract(_player.getLocation().toVector()));
        return _place.getWorld().hasCollisionsIn(body);
    }
}
