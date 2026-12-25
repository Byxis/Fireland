package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import fr.byxis.fireland.hub.moderation.ReturnPoint;
import fr.byxis.fireland.hub.moderation.ReturnPoints;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

/**
 * Who builds instead of playing. A builder is in the world of the builders, in creative mode, while the inventory of the game
 * waits for them. What is written on the player tells if they are in the mode, so a disconnection or a crash does not end it.
 * Call every method on the main thread.
 */
public class BuildMode
{
    /** The name of the data that is on a player during the mode. */
    public static final String DATA = "build-mode";
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 20;

    private final String m_world;
    private final List<BuildRefusal> m_refusals;
    private final ReturnPlaces m_places;
    private final ReturnPoints m_points;
    private final ReturnPoints m_lastPlaces;
    private final InventoryAside m_inventories;
    private final Messages m_messages;
    private final Logger m_logger;
    private final Set<UUID> m_crossing = new HashSet<>();

    /**
     * Create the mode.
     *
     * @param _world       the name of the world of the builders
     * @param _refusals    when a player cannot enter
     * @param _places      chooses where they come back to
     * @param _points      keeps it on them
     * @param _lastPlaces  keeps on them where they were building
     * @param _inventories keeps their inventory on them
     * @param _messages    the texts
     * @param _logger      reports what is lost
     */
    public BuildMode(String _world, List<BuildRefusal> _refusals, ReturnPlaces _places, ReturnPoints _points,
                     ReturnPoints _lastPlaces, InventoryAside _inventories, Messages _messages, Logger _logger)
    {
        this.m_world = _world;
        this.m_refusals = List.copyOf(_refusals);
        this.m_places = _places;
        this.m_points = _points;
        this.m_lastPlaces = _lastPlaces;
        this.m_inventories = _inventories;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Tell if a player is in the mode.
     *
     * @param _player the player
     * @return whether they build
     */
    public boolean isInside(Player _player)
    {
        return m_points.isKept(_player);
    }

    /**
     * Tell if a world is the one of the builders.
     *
     * @param _world the world
     * @return whether they build there
     */
    public boolean isBuildWorld(World _world)
    {
        return _world.getName().equals(m_world);
    }

    /**
     * Tell if the mode itself is moving a player between the two worlds.
     *
     * @param _player the player
     * @return whether the trip is allowed
     */
    public boolean isCrossing(Player _player)
    {
        return m_crossing.contains(_player.getUniqueId());
    }

    /**
     * Bring a player into the mode, unless the game needs them.
     *
     * @param _player the player
     */
    public void enter(Player _player)
    {
        Optional<HubMessage> refusal = findRefusal(_player);
        World world = Bukkit.getWorld(m_world);
        if (refusal.isPresent())
        {
            m_messages.error(_player, refusal.get());
            return;
        }
        if (world == null)
        {
            m_logger.log(Level.SEVERE, "Nobody can build, the world {0} does not exist", m_world);
            m_messages.error(_player, HubMessage.BUILD_NO_WORLD);
            return;
        }
        _player.closeInventory();
        _player.leaveVehicle();
        Location start = _player.getLocation();
        m_points.write(_player, Place.of(m_places.choose(_player)));
        m_inventories.put(_player);
        _player.setGameMode(GameMode.CREATIVE);
        if (_player.getGameMode() == GameMode.CREATIVE && cross(_player, placeIn(world, _player)))
        {
            _player.setFallDistance(0);
            m_messages.success(_player, HubMessage.BUILD_ENTERED);
            return;
        }
        m_inventories.read(_player).ifPresent(items -> finish(_player, m_points.read(_player), items));
        _player.teleport(start);
        m_messages.error(_player, HubMessage.BUILD_REFUSED);
    }

    private Optional<HubMessage> findRefusal(Player _player)
    {
        if (isInside(_player))
        {
            return Optional.of(HubMessage.BUILD_ALREADY);
        }
        if (_player.isDead())
        {
            return Optional.of(HubMessage.STAFF_MODE_DEAD);
        }
        return m_refusals.stream().filter(refusal -> refusal.isActive().test(_player)).map(BuildRefusal::message)
                .findFirst();
    }

    private Location placeIn(World _world, Player _player)
    {
        Optional<Location> last = m_lastPlaces.isKept(_player)
                ? m_lastPlaces.read(_player).place().flatMap(Place::find) : Optional.empty();
        return last.filter(place -> place.getWorld().equals(_world)).orElseGet(_world::getSpawnLocation);
    }

    /**
     * End the mode of a player who asks for it.
     *
     * @param _player the player
     */
    public void leave(Player _player)
    {
        if (isInside(_player))
        {
            bringBack(_player);
        }
        else
        {
            m_messages.error(_player, HubMessage.BUILD_OUTSIDE);
        }
    }

    /**
     * End the mode of a player who starts another activity. Nothing happens if they are not building.
     *
     * @param _player the player
     */
    public void interrupt(Player _player)
    {
        if (isInside(_player))
        {
            bringBack(_player);
        }
    }

    /**
     * Welcome a player who connects. A builder goes on, unless the world of the builders is not there any more: the server
     * then moved them to the map, where the inventory of the creative mode must never arrive.
     *
     * @param _player the player
     */
    public void join(Player _player)
    {
        if (isInside(_player) && !isBuildWorld(_player.getWorld()))
        {
            bringBack(_player);
        }
    }

    /**
     * End the mode of the builders who lost the permission.
     */
    public void run()
    {
        for (Player player : List.copyOf(Bukkit.getOnlinePlayers()))
        {
            if (isInside(player) && !player.hasPermission(HubPermission.BUILD_USE.path()))
            {
                bringBack(player);
            }
        }
    }

    private void bringBack(Player _player)
    {
        Optional<ItemStack[]> items = m_inventories.read(_player);
        if (items.isEmpty())
        {
            m_messages.error(_player, HubMessage.BUILD_INVENTORY_LOST);
            return;
        }
        _player.closeInventory();
        _player.leaveVehicle();
        ReturnPoint point = m_points.read(_player);
        Location left = _player.getLocation();
        Optional<Location> place = m_places.find(_player, point);
        boolean isAtPlace = place.isPresent() && cross(_player, place.get());
        if (!isAtPlace && !cross(_player, m_places.respawnOf(_player)))
        {
            m_logger.log(Level.WARNING, "{0} could not be brought back from the build mode", _player.getName());
            m_messages.error(_player, HubMessage.BUILD_STUCK);
            return;
        }
        if (isBuildWorld(left.getWorld()))
        {
            m_lastPlaces.write(_player, Place.of(left));
        }
        finish(_player, point, items.get());
        MessageKey message = HubMessage.BUILD_LEFT;
        if (!isAtPlace)
        {
            m_logger.log(Level.WARNING, "The place where {0} entered the build mode is lost", _player.getName());
            message = HubMessage.STAFF_MODE_PLACE_LOST;
        }
        m_messages.success(_player, message);
    }

    private void finish(Player _player, ReturnPoint _point, ItemStack... _items)
    {
        m_points.remove(_player);
        m_inventories.giveBack(_player, _items);
        _player.setVelocity(new Vector());
        _player.setFallDistance(0);
        _player.setGameMode(_point.mode());
        _point.flight().giveTo(_player);
    }

    private boolean cross(Player _player, Location _place)
    {
        m_crossing.add(_player.getUniqueId());
        try
        {
            return _player.teleport(_place);
        }
        finally
        {
            m_crossing.remove(_player.getUniqueId());
        }
    }
}
