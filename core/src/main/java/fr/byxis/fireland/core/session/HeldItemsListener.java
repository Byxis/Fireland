package fr.byxis.fireland.core.session;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Keeps what a player holds when they leave, and gives it back when they return, after a crash too.
 */
public class HeldItemsListener implements Listener
{
    private final HeldItems m_items;

    /**
     * Create the listener.
     *
     * @param _items the items held by the players
     */
    public HeldItemsListener(HeldItems _items)
    {
        this.m_items = _items;
    }

    /**
     * Give the items back, after the listeners that move the player to another place.
     *
     * @param _event the player who joins
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        if (_event.getPlayer().isOnline())
        {
            m_items.giveBack(_event.getPlayer());
        }
    }

    /**
     * Keep the items of a player who disconnects while a container is open, after the menus that clean their own slots.
     *
     * @param _event the container that closes
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClose(InventoryCloseEvent _event)
    {
        if (_event.getReason() == InventoryCloseEvent.Reason.DISCONNECT && _event.getPlayer() instanceof Player player)
        {
            m_items.setAside(player);
        }
    }

    /**
     * Keep the items held in the own inventory of a player. The ones of a player who dies by leaving fall with the others.
     *
     * @param _event the player who leaves
     */
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onQuit(PlayerQuitEvent _event)
    {
        Player player = _event.getPlayer();
        m_items.setAside(player);
        if (player.isDead())
        {
            m_items.drop(player);
        }
    }
}
