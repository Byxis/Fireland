package fr.byxis.fireland.core.session;

import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Messages;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Load the players who connect and save the players who leave. Nobody plays without their data, because empty data
 * could then replace the real one.
 */
public class SessionListener implements Listener
{
    private final Sessions m_sessions;
    private final Messages m_messages;
    private final Logger m_logger;

    /**
     * Create the listener.
     *
     * @param _sessions the data of the players
     * @param _messages the texts
     * @param _logger   the logger that reports a player who could not be loaded
     */
    public SessionListener(Sessions _sessions, Messages _messages, Logger _logger)
    {
        this.m_sessions = _sessions;
        this.m_messages = _messages;
        this.m_logger = _logger;
    }

    /**
     * Load a player who is allowed to join, and refuse them if their data is not available.
     *
     * @param _event the connection, which Paper handles off the main thread
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPreLogin(AsyncPlayerPreLoginEvent _event)
    {
        if (_event.getLoginResult() != AsyncPlayerPreLoginEvent.Result.ALLOWED)
        {
            return;
        }
        try
        {
            m_sessions.load(_event.getUniqueId());
        }
        catch (RuntimeException e)
        {
            m_logger.log(Level.SEVERE, "Could not load the player " + _event.getName(), e);
            _event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
                    m_messages.textInEveryLanguage(CoreMessage.SESSION_UNAVAILABLE));
        }
    }

    /**
     * Mark a player as connected, before any other listener needs their data.
     *
     * @param _event the player who enters the world
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        if (!m_sessions.join(player.getUniqueId()))
        {
            m_logger.log(Level.SEVERE, "{0} entered without their data", player.getName());
            player.kick(m_messages.text(player, CoreMessage.SESSION_UNAVAILABLE));
        }
    }

    /**
     * Save a player who leaves, after every other listener.
     *
     * @param _event the player who leaves the world
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent _event)
    {
        m_sessions.leave(_event.getPlayer().getUniqueId());
    }
}
