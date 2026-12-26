package fr.byxis.fireland.hub.map;

import com.sk89q.worldedit.IncompleteRegionException;
import com.sk89q.worldedit.WorldEdit;
import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.regions.Region;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.building.BuildMode;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What the builders do with the limits of the zones.
 */
public class ZoneEditor
{
    private static final double MIDDLE = 0.5;

    private final BuildMode m_mode;
    private final MapZones m_zones;
    private final Predicate<String> m_isBusy;
    private final Function<Player, Optional<Area>> m_selection;
    private final int m_limit;
    private final Messages m_messages;

    /**
     * Create the editor.
     *
     * @param _mode      tells who builds
     * @param _zones     every zone
     * @param _isBusy    tells if a zone is being read, by its name
     * @param _selection gives what a builder selected
     * @param _limit     the longest side of a zone
     * @param _messages  the texts
     */
    public ZoneEditor(BuildMode _mode, MapZones _zones, Predicate<String> _isBusy, Function<Player, Optional<Area>> _selection,
                      int _limit, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_zones = _zones;
        this.m_isBusy = _isBusy;
        this.m_selection = _selection;
        this.m_limit = _limit;
        this.m_messages = _messages;
    }

    /**
     * Read the selection of WorldEdit.
     *
     * @param _player the builder
     * @return the limits seen from above, or empty if they did not select two corners in their world
     */
    public static Optional<Area> readSelection(Player _player)
    {
        try
        {
            Region region = WorldEdit.getInstance().getSessionManager().get(BukkitAdapter.adapt(_player))
                    .getSelection(BukkitAdapter.adapt(_player.getWorld()));
            Location first = BukkitAdapter.adapt(_player.getWorld(), region.getMinimumPoint());
            Location last = BukkitAdapter.adapt(_player.getWorld(), region.getMaximumPoint());
            return Optional.of(new Area(first.getBlockX(), first.getBlockZ(), last.getBlockX(), last.getBlockZ()));
        }
        catch (IncompleteRegionException e)
        {
            return Optional.empty();
        }
    }

    /**
     * Create a zone with the selection of a builder.
     *
     * @param _player the builder
     * @param _name   the name of the zone
     */
    public void create(Player _player, String _name)
    {
        findSelection(_player).ifPresent(area -> create(_player, _name, area));
    }

    /**
     * Create a zone.
     *
     * @param _player the builder
     * @param _name   the name of the zone
     * @param _area   its limits
     */
    public void create(Player _player, String _name, Area _area)
    {
        if (!isBuilding(_player))
        {
            return;
        }
        Optional<HubMessage> problem = findNameProblem(_name);
        if (problem.isPresent())
        {
            m_messages.error(_player, problem.get(), MapZone.placeholder(_name));
        }
        else if (accepts(_player, _name, _area))
        {
            MapZone zone = new MapZone(_name, _area);
            m_zones.put(zone);
            tell(_player, zone, HubMessage.ZONE_CREATED);
        }
    }

    /**
     * Tell why a new zone cannot have a name.
     *
     * @param _name the name
     * @return the reason, or empty if the name is free
     */
    public Optional<HubMessage> findNameProblem(String _name)
    {
        if (!MapZone.isName(_name))
        {
            return Optional.of(HubMessage.ZONE_NAME);
        }
        return m_zones.find(_name).map(zone -> HubMessage.ZONE_EXISTS);
    }

    /**
     * Give a zone the selection of a builder.
     *
     * @param _player the builder
     * @param _zone   the zone
     */
    public void resize(Player _player, MapZone _zone)
    {
        findSelection(_player).ifPresent(area -> resize(_player, _zone, area));
    }

    /**
     * Give a zone other limits.
     *
     * @param _player the builder
     * @param _zone   the zone
     * @param _area   its new limits
     */
    public void resize(Player _player, MapZone _zone, Area _area)
    {
        if (!isBuilding(_player))
        {
            return;
        }
        if (m_isBusy.test(_zone.name()))
        {
            m_messages.error(_player, HubMessage.ZONE_BUSY, MapZone.placeholder(_zone.name()));
        }
        else if (accepts(_player, _zone.name(), _area))
        {
            m_zones.resize(_zone.resize(_area));
            tell(_player, _zone.resize(_area), HubMessage.ZONE_RESIZED);
        }
    }

    private Optional<Area> findSelection(Player _player)
    {
        if (!isBuilding(_player))
        {
            return Optional.empty();
        }
        Optional<Area> selection = m_selection.apply(_player);
        if (selection.isEmpty())
        {
            m_messages.error(_player, HubMessage.ZONE_NO_SELECTION);
        }
        return selection;
    }

    private boolean isBuilding(Player _player)
    {
        boolean isInside = m_mode.isInside(_player);
        if (!isInside)
        {
            m_messages.error(_player, HubMessage.BUILD_OUTSIDE);
        }
        return isInside;
    }

    /**
     * Tell if a zone can have some limits, and explain why it cannot.
     *
     * @param _sender who chose them
     * @param _name   the name of the zone, which can exist already
     * @param _area   the limits
     * @return whether they are not too large and not over another zone
     */
    public boolean accepts(CommandSender _sender, String _name, Area _area)
    {
        if (_area.width() > m_limit || _area.length() > m_limit)
        {
            m_messages.error(_sender, HubMessage.ZONE_TOO_LARGE, Placeholders.number("width", _area.width()),
                    Placeholders.number("length", _area.length()), Placeholders.number("limit", m_limit));
            return false;
        }
        Optional<MapZone> other = m_zones.findOverlap(_name, _area);
        if (other.isPresent())
        {
            m_messages.error(_sender, HubMessage.ZONE_OVERLAPS, MapZone.placeholder(other.get().name()));
            return false;
        }
        return true;
    }

    /**
     * Tell the name and the size of a zone.
     *
     * @param _reader  who reads it
     * @param _zone    the zone
     * @param _message the text, with the placeholders {@code zone}, {@code width} and {@code length}
     */
    void tell(CommandSender _reader, MapZone _zone, HubMessage _message)
    {
        m_messages.success(_reader, _message, MapZone.placeholder(_zone.name()), Placeholders.number("width", _zone.area().width()),
                Placeholders.number("length", _zone.area().length()));
    }

    /**
     * Bring a player to the middle of a zone. They enter the build mode first if they were in the game.
     *
     * @param _player the builder or the reviewer
     * @param _zone   the zone
     */
    public void go(Player _player, MapZone _zone)
    {
        if (!m_mode.isInside(_player))
        {
            m_mode.enter(_player);
        }
        if (!m_mode.isInside(_player))
        {
            return;
        }
        World world = _player.getWorld();
        int x = _zone.area().minX() + _zone.area().width() / 2;
        int z = _zone.area().minZ() + _zone.area().length() / 2;
        world.getChunkAtAsync(Area.chunkOf(x), Area.chunkOf(z)).thenAccept(chunk ->
        {
            if (m_mode.isInside(_player))
            {
                Location from = _player.getLocation();
                _player.teleport(new Location(world, x + MIDDLE, world.getHighestBlockYAt(x, z) + 1, z + MIDDLE,
                        from.getYaw(), from.getPitch()));
            }
        });
    }
}
