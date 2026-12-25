package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.moderation.ReturnPlaces;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Takes a player out of a wall that an update built where they had disconnected. It looks once for each player after each
 * update, otherwise a player could cross a ceiling by connecting again in a narrow place.
 */
public class WallListener implements Listener
{
    private final String m_world;
    private final UpdatedMap m_map;
    private final ReturnPlaces m_places;
    private final NamespacedKey m_key;

    /**
     * Create the listener.
     *
     * @param _plugin the plugin that owns the data of the players
     * @param _world  the name of the real map
     * @param _map    the real map
     * @param _places finds a free place
     */
    public WallListener(Plugin _plugin, String _world, UpdatedMap _map, ReturnPlaces _places)
    {
        this.m_world = _world;
        this.m_map = _map;
        this.m_places = _places;
        this.m_key = new NamespacedKey(_plugin, "map-seen");
    }

    /**
     * Move the player if they are in a block.
     *
     * @param _event the player who connects
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_map.last().ifPresent(update -> check(_event.getPlayer(), update.mark()));
    }

    private void check(Player _player, String _mark)
    {
        PersistentDataContainer data = _player.getPersistentDataContainer();
        if (_mark.equals(data.get(m_key, PersistentDataType.STRING)))
        {
            return;
        }
        data.set(m_key, PersistentDataType.STRING, _mark);
        Location place = _player.getLocation();
        if (!place.getWorld().getName().equals(m_world) || _player.getGameMode() == GameMode.SPECTATOR)
        {
            return;
        }
        Location free = m_places.findFree(_player, place).orElseGet(() -> m_places.respawnOf(_player));
        if (!free.equals(place))
        {
            _player.teleport(free);
        }
    }
}
