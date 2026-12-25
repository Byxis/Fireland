package fr.byxis.fireland.hub.moderation;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import org.bukkit.entity.Entity;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerAdvancementDoneEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractAtEntityEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Follows the connections of the moderators, and refuses what could change the game or their inventory during the staff mode.
 */
public class StaffModeListener implements Listener
{
    private final StaffMode m_mode;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _mode     who is in the mode
     * @param _messages the texts
     */
    public StaffModeListener(StaffMode _mode, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_messages = _messages;
    }

    /**
     * End the mode of a moderator who comes back, before another listener reads their place or their game mode.
     *
     * @param _event the player who connects
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_mode.join(_event.getPlayer());
    }

    /**
     * Forget a player who leaves, after the other listeners.
     *
     * @param _event the player who leaves
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(PlayerQuitEvent _event)
    {
        m_mode.quit(_event.getPlayer());
    }

    /**
     * Refuse another game mode, which would leave a moderator hidden among the players.
     *
     * @param _event the change
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent _event)
    {
        if (m_mode.isInside(_event.getPlayer().getUniqueId()))
        {
            _event.setCancelled(true);
            m_messages.error(_event.getPlayer(), HubMessage.STAFF_MODE_GAME_MODE);
        }
    }

    /**
     * Keep an advancement silent, because its message would tell everyone that a moderator is there. An item taken from a player
     * can finish one.
     *
     * @param _event the advancement
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onAdvancement(PlayerAdvancementDoneEvent _event)
    {
        if (m_mode.isInside(_event.getPlayer().getUniqueId()))
        {
            _event.message(null);
        }
    }

    /**
     * Refuse the damage that hurts even a spectator, such as the void or /kill.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent _event)
    {
        refuse(_event.getEntity(), _event);
    }

    /**
     * Refuse a death without damage, which another plugin can cause.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent _event)
    {
        refuse(_event.getEntity(), _event);
    }

    /**
     * Refuse the use of an item or of a block.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Refuse a click on a creature or on a player.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteractEntity(PlayerInteractEntityEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    /**
     * Refuse a click on a part of an entity, such as an armor stand.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteractAtEntity(PlayerInteractAtEntityEvent _event)
    {
        refuse(_event.getPlayer(), _event);
    }

    private void refuse(Entity _entity, Cancellable _event)
    {
        if (m_mode.isInside(_entity.getUniqueId()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Leave the moderators out of the number and of the names of the list of the servers.
     *
     * @param _event the answer to a player who reads the list
     */
    @EventHandler(priority = EventPriority.LOW)
    public void onPing(PaperServerListPingEvent _event)
    {
        _event.setNumPlayers(Math.max(0, _event.getNumPlayers() - m_mode.count()));
        _event.getListedPlayers().removeIf(player -> m_mode.isInside(player.id()));
    }
}
