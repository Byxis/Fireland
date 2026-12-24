package fr.byxis.fireland.economy.token;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Remember the tokens of the connected players, to show them.
 */
public class TokensListener implements Listener
{
    private final Tokens m_tokens;

    /**
     * Create the listener.
     *
     * @param _tokens the tokens
     */
    public TokensListener(Tokens _tokens)
    {
        this.m_tokens = _tokens;
    }

    /**
     * Start to remember the balance, before another module gives tokens to a player who connects.
     *
     * @param _event the connection
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_tokens.connect(_event.getPlayer().getUniqueId());
    }

    /**
     * Forget the balance.
     *
     * @param _event the disconnection
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_tokens.disconnect(_event.getPlayer().getUniqueId());
    }
}
