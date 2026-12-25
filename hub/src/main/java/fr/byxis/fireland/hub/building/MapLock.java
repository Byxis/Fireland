package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.HubPermission;
import java.util.List;
import java.util.Set;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Closes the real map to everybody who builds, except during a maintenance. The maintenance is written in the main world, so it
 * goes on after a restart. Call the methods that open, close or welcome on the main thread.
 */
public class MapLock
{
    private static final List<HubPermission> STAFF =
            List.of(HubPermission.MAP_PUBLISH, HubPermission.BUILD_USE, HubPermission.STAFF_MODE);

    private final Set<String> m_worlds;
    private final NamespacedKey m_key;
    private final Messages m_messages;
    private volatile boolean m_isOpen;

    /**
     * Create the lock, in the state of the last stop of the server.
     *
     * @param _plugin   the plugin that owns the data
     * @param _worlds   the names of the worlds of the real map
     * @param _messages the texts
     */
    public MapLock(Plugin _plugin, Set<String> _worlds, Messages _messages)
    {
        this.m_worlds = Set.copyOf(_worlds);
        this.m_key = new NamespacedKey(_plugin, "map-open");
        this.m_messages = _messages;
        this.m_isOpen = data().getKeys().contains(m_key);
    }

    private static PersistentDataContainer data()
    {
        return Bukkit.getWorlds().getFirst().getPersistentDataContainer();
    }

    /**
     * Tell if nobody can build in a world.
     *
     * @param _world the name of the world
     * @return whether it is part of the real map, outside a maintenance
     */
    public boolean isClosed(String _world)
    {
        return !m_isOpen && m_worlds.contains(_world);
    }

    /**
     * Tell if nobody can build in a world.
     *
     * @param _world the world
     * @return whether it is part of the real map, outside a maintenance
     */
    public boolean isClosed(World _world)
    {
        return isClosed(_world.getName());
    }

    /**
     * Explain to a builder why nothing changed.
     *
     * @param _player the builder
     */
    public void explain(Player _player)
    {
        m_messages.error(_player, HubMessage.MAP_CLOSED);
    }

    /**
     * Start a maintenance, unless somebody plays.
     *
     * @param _sender who asks for it
     */
    public void open(CommandSender _sender)
    {
        if (m_isOpen)
        {
            m_messages.error(_sender, HubMessage.MAP_ALREADY_OPEN);
            return;
        }
        List<String> players = Bukkit.getOnlinePlayers().stream().filter(player -> !isStaff(player)).map(Player::getName)
                .sorted().toList();
        if (!players.isEmpty())
        {
            m_messages.error(_sender, HubMessage.MAP_PLAYERS, Placeholder.unparsed("players", String.join(", ", players)));
            return;
        }
        m_isOpen = true;
        data().set(m_key, PersistentDataType.BOOLEAN, true);
        m_messages.success(_sender, HubMessage.MAP_OPENED);
    }

    private static boolean isStaff(Player _player)
    {
        return STAFF.stream().anyMatch(permission -> _player.hasPermission(permission.path()));
    }

    /**
     * End the maintenance.
     *
     * @param _sender who asks for it
     */
    public void close(CommandSender _sender)
    {
        if (!m_isOpen)
        {
            m_messages.error(_sender, HubMessage.MAP_ALREADY_CLOSED);
            return;
        }
        m_isOpen = false;
        data().remove(m_key);
        m_messages.success(_sender, HubMessage.MAP_CLOSED_AGAIN);
    }

    /**
     * Remind a reviewer who connects that the map is open.
     *
     * @param _player the player
     */
    public void join(Player _player)
    {
        if (m_isOpen && _player.hasPermission(HubPermission.MAP_PUBLISH.path()))
        {
            m_messages.info(_player, HubMessage.MAP_STILL_OPEN);
        }
    }
}
