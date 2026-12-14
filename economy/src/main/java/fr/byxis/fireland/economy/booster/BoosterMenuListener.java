package fr.byxis.fireland.economy.booster;

import fr.byxis.fireland.economy.token.TokensChangedEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Keep the balance of the open menus of the boosters up to date.
 */
public class BoosterMenuListener implements Listener
{
    private final BoosterMenu m_menu;

    /**
     * Create the listener.
     *
     * @param _menu the menu
     */
    public BoosterMenuListener(BoosterMenu _menu)
    {
        this.m_menu = _menu;
    }

    /**
     * Show the new balance.
     *
     * @param _event the change
     */
    @EventHandler
    public void onTokensChanged(TokensChangedEvent _event)
    {
        Player player = Bukkit.getPlayer(_event.getPlayerId());
        if (player != null)
        {
            m_menu.refreshTokens(player);
        }
    }
}
