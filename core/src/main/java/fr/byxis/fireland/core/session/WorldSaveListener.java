package fr.byxis.fireland.core.session;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldSaveEvent;

/**
 * Save everything in one tick: the worlds, the inventories and the data of every player. It happens when the server saves
 * its first world, and when a player leaves, because the server then writes their inventory. A crash brings everything
 * back to the same moment, so nothing is lost nor copied between two players.
 */
public class WorldSaveListener implements Listener
{
    private final Sessions m_sessions;
    private final Runnable m_saveServer;
    private boolean m_isSaving;
    private boolean m_hasDeparture;

    /**
     * Create the listener.
     *
     * @param _sessions   the data of the players
     * @param _saveServer writes the worlds and the inventories of the connected players
     */
    public WorldSaveListener(Sessions _sessions, Runnable _saveServer)
    {
        this.m_sessions = _sessions;
        this.m_saveServer = _saveServer;
    }

    /**
     * Save everything once for all the worlds. The worlds written by this save send the same event, which is ignored.
     *
     * @param _event the save of one world
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onWorldSave(WorldSaveEvent _event)
    {
        if (!m_isSaving && _event.getWorld().equals(Bukkit.getWorlds().getFirst()))
        {
            saveEverything();
        }
    }

    /**
     * Remember that a player left, after every other listener. The server writes their inventory right after this event.
     *
     * @param _event the player who leaves the world
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent _event)
    {
        m_sessions.leave(_event.getPlayer().getUniqueId());
        m_hasDeparture = true;
    }

    /**
     * Save everything once for all the players who left during the tick, for example before a planned restart.
     *
     * @param _event the end of the tick
     */
    @EventHandler
    public void onTickEnd(ServerTickEndEvent _event)
    {
        if (m_hasDeparture)
        {
            saveEverything();
        }
    }

    private void saveEverything()
    {
        m_isSaving = true;
        m_hasDeparture = false;
        try
        {
            m_saveServer.run();
            m_sessions.saveAll();
        }
        finally
        {
            m_isSaving = false;
        }
    }
}
