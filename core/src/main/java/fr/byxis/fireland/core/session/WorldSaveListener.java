package fr.byxis.fireland.core.session;

import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldSaveEvent;

/**
 * Save the players when the server saves its first world. The inventories are written at the same tick, so an item and
 * its price are always saved together.
 */
public class WorldSaveListener implements Listener
{
    private final Sessions m_sessions;
    private final Runnable m_saveInventories;

    /**
     * Create the listener.
     *
     * @param _sessions        the data of the players
     * @param _saveInventories writes what the server keeps about the connected players
     */
    public WorldSaveListener(Sessions _sessions, Runnable _saveInventories)
    {
        this.m_sessions = _sessions;
        this.m_saveInventories = _saveInventories;
    }

    /**
     * Save once for all the worlds.
     *
     * @param _event the save of one world
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldSave(WorldSaveEvent _event)
    {
        if (_event.getWorld().equals(Bukkit.getWorlds().getFirst()))
        {
            m_saveInventories.run();
            m_sessions.saveAll();
        }
    }
}
