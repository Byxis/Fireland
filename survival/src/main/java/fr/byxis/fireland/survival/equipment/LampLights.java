package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bukkit.FluidCollisionMode;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.type.Light;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * Light what the players look at when they hold a lamp that is on. The lights are only sent to the games of the players around, and
 * never placed in the world. Run it on the main thread.
 */
class LampLights
{
    /** How often the lights follow the eyes of the players. */
    static final long PERIOD_TICKS = 2;

    private static final double VISIBLE_DISTANCE = 64;
    /** Each lamp makes the game of the viewer draw the places around again, so a crowd must not slow it down. */
    private static final int VISIBLE_LAMPS = 8;
    private static final double STEP_BACK = 0.5;
    private static final double BEFORE_THE_WALL = 0.1;

    private final ItemCatalog m_items;
    private final LampBeam m_beam;
    private final Map<UUID, Shown> m_shown = new HashMap<>();

    LampLights(ItemCatalog _items, LampBeam _beam)
    {
        this.m_items = _items;
        this.m_beam = _beam;
    }

    void run(Collection<? extends Player> _players)
    {
        m_shown.keySet().retainAll(_players.stream().map(Player::getUniqueId).collect(Collectors.toSet()));
        List<Beam> beams = _players.stream().filter(this::isLighting).map(this::createBeam).toList();
        _players.forEach(viewer -> show(viewer, findVisible(viewer, beams)));
    }

    private boolean isLighting(Player _player)
    {
        return !_player.isDead() && _player.getGameMode() != GameMode.SPECTATOR && Lamp.isHeld(_player.getInventory(), m_items);
    }

    private Beam createBeam(Player _player)
    {
        Location eyes = _player.getEyeLocation();
        Vector direction = eyes.getDirection();
        Map<BlockPosition, Integer> lights = new HashMap<>();
        m_beam.lightsWithin(findFreeDistance(eyes, direction)).forEach((distance, level) ->
                placeLight(lights, eyes, direction.clone().multiply(distance), level));
        return new Beam(_player, eyes, lights);
    }

    private double findFreeDistance(Location _eyes, Vector _direction)
    {
        RayTraceResult wall = _eyes.getWorld().rayTraceBlocks(_eyes, _direction, m_beam.range(),
                FluidCollisionMode.NEVER, true);
        return wall == null ? m_beam.range()
                : Math.max(0, wall.getHitPosition().distance(_eyes.toVector()) - BEFORE_THE_WALL);
    }

    /**
     * Put a light in the closest free block, going back towards the player, so a plant or a slab never disappears. A place that is
     * already brighter needs none.
     *
     * @param _lights   the lights of the lamp, to complete
     * @param _eyes     the eyes of the player
     * @param _offset   where the light should be, from the eyes
     * @param _level    its level
     */
    private static void placeLight(Map<BlockPosition, Integer> _lights, Location _eyes, Vector _offset, int _level)
    {
        int steps = (int) (_offset.length() / STEP_BACK);
        for (int step = 0; step <= steps; step++)
        {
            Block block = _eyes.clone().add(_offset.clone().multiply(steps == 0 ? 1 : 1 - (double) step / steps)).getBlock();
            if (canHoldLight(block))
            {
                if (block.getLightLevel() < _level)
                {
                    _lights.merge(Position.block(block.getLocation()), _level, Math::max);
                }
                return;
            }
        }
    }

    private static boolean canHoldLight(Block _block)
    {
        return _block.getType().isAir()
                || _block.getType() == Material.WATER && ((Levelled) _block.getBlockData()).getLevel() == 0;
    }

    private static Map<BlockPosition, Integer> findVisible(Player _viewer, List<Beam> _beams)
    {
        Location eyes = _viewer.getEyeLocation();
        Map<BlockPosition, Integer> lights = new HashMap<>();
        _beams.stream().filter(beam -> beam.isNear(eyes) && _viewer.canSee(beam.holder()))
                .sorted(Comparator.comparingDouble(beam -> beam.eyes().distanceSquared(eyes)))
                .limit(VISIBLE_LAMPS)
                .forEach(beam -> beam.lights().forEach((place, level) -> lights.merge(place, level, Math::max)));
        return lights;
    }

    /**
     * Send what changed since the last time. A game that enters another world forgets the lights by itself.
     *
     * @param _viewer the player who sees the lights
     * @param _lights every light that they must see now
     */
    private void show(Player _viewer, Map<BlockPosition, Integer> _lights)
    {
        World world = _viewer.getWorld();
        Shown last = m_shown.put(_viewer.getUniqueId(), new Shown(world.getUID(), _lights));
        Map<BlockPosition, Integer> old = last != null && last.world().equals(world.getUID()) ? last.lights() : Map.of();
        Map<Position, BlockData> changes = new HashMap<>();
        old.keySet().stream().filter(place -> !_lights.containsKey(place) && isLoaded(world, place))
                .forEach(place -> changes.put(place, dataAt(world, place)));
        _lights.forEach((place, level) ->
        {
            if (!level.equals(old.get(place)))
            {
                changes.put(place, createLight(level, dataAt(world, place).getMaterial() == Material.WATER));
            }
        });
        if (!changes.isEmpty())
        {
            _viewer.sendMultiBlockChange(changes);
        }
    }

    private static boolean isLoaded(World _world, BlockPosition _place)
    {
        return _world.isChunkLoaded(_place.blockX() >> 4, _place.blockZ() >> 4);
    }

    private static BlockData dataAt(World _world, BlockPosition _place)
    {
        return _world.getBlockData(_place.blockX(), _place.blockY(), _place.blockZ());
    }

    private static BlockData createLight(int _level, boolean _isInWater)
    {
        Light light = (Light) Material.LIGHT.createBlockData();
        light.setLevel(_level);
        light.setWaterlogged(_isInWater);
        return light;
    }

    private record Beam(Player holder, Location eyes, Map<BlockPosition, Integer> lights)
    {
        private boolean isNear(Location _viewer)
        {
            return eyes.getWorld().equals(_viewer.getWorld())
                    && eyes.distanceSquared(_viewer) <= VISIBLE_DISTANCE * VISIBLE_DISTANCE;
        }
    }

    private record Shown(UUID world, Map<BlockPosition, Integer> lights)
    {
    }
}
