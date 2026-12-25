package fr.byxis.fireland.hub.map.border;

import fr.byxis.fireland.hub.building.BuildMode;
import fr.byxis.fireland.hub.map.Area;
import fr.byxis.fireland.hub.map.MapZones;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Shows each builder the borders of the zones around them. They follow the builder and the state of the zones.
 */
public class ZoneBorders
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 5;

    private static final int GROUND_REACH = 64;
    private static final int CHUNK_BITS = 4;

    private final NamespacedKey m_hidden;
    private final BuildMode m_mode;
    private final MapZones m_zones;
    private final Function<Player, Optional<Area>> m_sketches;
    private final BiFunction<Player, BorderShape, Collection<Entity>> m_painter;
    private final Map<UUID, Map<BorderShape, Collection<Entity>>> m_seen = new HashMap<>();

    /**
     * Create the borders.
     *
     * @param _plugin   the plugin that remembers who hides them
     * @param _mode     tells who builds
     * @param _zones    every zone
     * @param _sketches gives the limits that a builder is choosing
     * @param _painter  draws a piece for a builder
     */
    public ZoneBorders(Plugin _plugin, BuildMode _mode, MapZones _zones, Function<Player, Optional<Area>> _sketches,
                       BorderPainter _painter)
    {
        this(_plugin, _mode, _zones, _sketches, _painter::paint);
    }

    /**
     * Create the borders with another way to draw, for the tests.
     *
     * @param _plugin   the plugin that remembers who hides them
     * @param _mode     tells who builds
     * @param _zones    every zone
     * @param _sketches gives the limits that a builder is choosing
     * @param _painter  draws a piece for a builder
     */
    ZoneBorders(Plugin _plugin, BuildMode _mode, MapZones _zones, Function<Player, Optional<Area>> _sketches,
                BiFunction<Player, BorderShape, Collection<Entity>> _painter)
    {
        this.m_hidden = new NamespacedKey(_plugin, "zone-borders-hidden");
        this.m_mode = _mode;
        this.m_zones = _zones;
        this.m_sketches = _sketches;
        this.m_painter = _painter;
    }

    /**
     * Tell if a builder sees the borders.
     *
     * @param _player the builder
     * @return whether they did not hide them
     */
    public boolean isShown(Player _player)
    {
        return !_player.getPersistentDataContainer().has(m_hidden);
    }

    /**
     * Show or hide the borders for a builder, who keeps this choice.
     *
     * @param _player the builder
     */
    public void toggle(Player _player)
    {
        if (isShown(_player))
        {
            _player.getPersistentDataContainer().set(m_hidden, PersistentDataType.BOOLEAN, true);
        }
        else
        {
            _player.getPersistentDataContainer().remove(m_hidden);
        }
    }

    /**
     * Draw what changed for every builder.
     */
    public void run()
    {
        Bukkit.getOnlinePlayers().forEach(this::update);
    }

    /**
     * Erase what a player saw, because they disconnect.
     *
     * @param _player the player
     */
    public void forget(Player _player)
    {
        Optional.ofNullable(m_seen.remove(_player.getUniqueId()))
                .ifPresent(seen -> seen.values().forEach(ZoneBorders::erase));
    }

    private void update(Player _player)
    {
        Set<BorderShape> wanted = shapesFor(_player);
        Map<BorderShape, Collection<Entity>> seen = m_seen.computeIfAbsent(_player.getUniqueId(), player -> new HashMap<>());
        seen.entrySet().removeIf(piece ->
        {
            boolean isKept = wanted.contains(piece.getKey()) && piece.getValue().stream().allMatch(Entity::isValid);
            if (!isKept)
            {
                erase(piece.getValue());
            }
            return !isKept;
        });
        wanted.forEach(shape -> seen.computeIfAbsent(shape, piece -> m_painter.apply(_player, piece)));
    }

    private Set<BorderShape> shapesFor(Player _player)
    {
        if (!m_mode.isInside(_player) || !m_mode.isBuildWorld(_player.getWorld()))
        {
            return Set.of();
        }
        Location place = _player.getLocation();
        BorderView view = new BorderView(place.getBlockX(), groundUnder(place), place.getBlockZ());
        Set<BorderShape> shapes = new HashSet<>();
        if (isShown(_player))
        {
            shapes.addAll(view.of(m_zones.all()));
        }
        m_sketches.apply(_player).ifPresent(area -> shapes.addAll(view.around(area, BorderColor.SKETCH)));
        shapes.removeIf(shape -> !_player.getWorld().isChunkLoaded(shape.x() >> CHUNK_BITS, shape.z() >> CHUNK_BITS));
        return shapes;
    }

    /**
     * Find the ground under a builder who flies, so the walls stay on it.
     *
     * @param _place where the builder is
     * @return the height just above the ground, or the one of the builder if it is too far
     */
    private static int groundUnder(Location _place)
    {
        int bottom = Math.max(_place.getWorld().getMinHeight(), _place.getBlockY() - GROUND_REACH);
        for (int y = Math.min(_place.getBlockY(), _place.getWorld().getMaxHeight()) - 1; y >= bottom; y--)
        {
            if (_place.getWorld().getBlockAt(_place.getBlockX(), y, _place.getBlockZ()).isSolid())
            {
                return y + 1;
            }
        }
        return _place.getBlockY();
    }

    private static void erase(Collection<Entity> _piece)
    {
        _piece.forEach(Entity::remove);
    }
}
