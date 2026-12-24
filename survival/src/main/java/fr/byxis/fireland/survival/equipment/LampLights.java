package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import io.papermc.paper.math.BlockPosition;
import io.papermc.paper.math.Position;
import java.util.Collection;
import java.util.HashMap;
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

/**
 * Light what the players look at when they hold a lamp that is on. The lights are only sent to the games of the players around, and
 * never placed in the world. Run it on the main thread.
 */
class LampLights
{
    /** How often the lights follow the eyes of the players. */
    static final long PERIOD_TICKS = 2;

    private static final double VISIBLE_DISTANCE = 64;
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
        Map<Player, Map<BlockPosition, Integer>> beams = new HashMap<>();
        _players.stream().filter(this::isLighting).forEach(player -> beams.put(player, findLights(player)));
        _players.forEach(viewer -> show(viewer, findVisible(viewer, beams)));
    }

    private boolean isLighting(Player _player)
    {
        return !_player.isDead() && _player.getGameMode() != GameMode.SPECTATOR && Lamp.isHeld(_player.getInventory(), m_items);
    }

    private Map<BlockPosition, Integer> findLights(Player _player)
    {
        Location eyes = _player.getEyeLocation();
        Map<BlockPosition, Integer> lights = new HashMap<>();
        m_beam.lightsWithin(findFreeDistance(eyes)).forEach((distance, level) -> placeLight(lights, eyes, distance, level));
        return lights;
    }

    private double findFreeDistance(Location _eyes)
    {
        RayTraceResult wall = _eyes.getWorld().rayTraceBlocks(_eyes, _eyes.getDirection(), m_beam.range(),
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
     * @param _distance how far the light should be
     * @param _level    its level
     */
    private static void placeLight(Map<BlockPosition, Integer> _lights, Location _eyes, double _distance, int _level)
    {
        for (double distance = _distance; distance >= 0; distance -= STEP_BACK)
        {
            Block block = _eyes.clone().add(_eyes.getDirection().multiply(distance)).getBlock();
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

    private static Map<BlockPosition, Integer> findVisible(Player _viewer, Map<Player, Map<BlockPosition, Integer>> _beams)
    {
        Map<BlockPosition, Integer> lights = new HashMap<>();
        _beams.forEach((holder, beam) ->
        {
            if (isNear(_viewer, holder) && _viewer.canSee(holder))
            {
                beam.forEach((place, level) -> lights.merge(place, level, Math::max));
            }
        });
        return lights;
    }

    private static boolean isNear(Player _viewer, Player _holder)
    {
        return _viewer.getWorld().equals(_holder.getWorld())
                && _viewer.getLocation().distanceSquared(_holder.getLocation()) <= VISIBLE_DISTANCE * VISIBLE_DISTANCE;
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

    private record Shown(UUID world, Map<BlockPosition, Integer> lights)
    {
    }
}
