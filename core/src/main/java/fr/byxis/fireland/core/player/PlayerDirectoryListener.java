package fr.byxis.fireland.core.player;

import fr.byxis.fireland.core.persistence.RepositoryException;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

/**
 * Store each player before they enter the world, because other tables refer to the players table.
 */
public class PlayerDirectoryListener implements Listener
{
    private final PlayerDirectory m_directory;
    private final Logger m_logger;

    /**
     * Create the listener.
     *
     * @param _directory the known players
     * @param _logger    the logger that reports a player who could not be stored
     */
    public PlayerDirectoryListener(PlayerDirectory _directory, Logger _logger)
    {
        this.m_directory = _directory;
        this.m_logger = _logger;
    }

    /**
     * Store a player who is allowed to join. A database error is logged and does not keep the player out.
     *
     * @param _event the connection, which Paper handles off the main thread
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onPreLogin(AsyncPlayerPreLoginEvent _event)
    {
        if (_event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED)
        {
            return;
        }
        try
        {
            m_directory.register(_event.getUniqueId(), _event.getName());
        }
        catch (RepositoryException e)
        {
            m_logger.log(Level.SEVERE, "Could not store the player " + _event.getName(), e);
        }
    }
}
