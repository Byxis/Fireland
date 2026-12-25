package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.Cancellable;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPortalEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.InventoryType;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerPortalEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps the items of the creative mode in the world of the builders: a builder leaves it only with the mode, and nobody else
 * enters it to take one.
 */
public class BuildListener implements Listener
{
    private final BuildMode m_mode;
    private final AllowedCommands m_commands;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _mode     who builds
     * @param _commands what a builder can type
     * @param _messages the texts
     */
    public BuildListener(BuildMode _mode, AllowedCommands _commands, Messages _messages)
    {
        this.m_mode = _mode;
        this.m_commands = _commands;
        this.m_messages = _messages;
    }

    /**
     * Check where a builder arrives, before another listener reads their inventory.
     *
     * @param _event the player who connects
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlayerJoinEvent _event)
    {
        m_mode.join(_event.getPlayer());
    }

    /**
     * Refuse to enter or to leave the world of the builders without the mode.
     *
     * @param _event the trip
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent _event)
    {
        refuseTrip(_event.getPlayer(), _event.getFrom(), _event.getTo(), _event);
    }

    /**
     * Refuse the same with a portal.
     *
     * @param _event the trip
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onPortal(PlayerPortalEvent _event)
    {
        refuseTrip(_event.getPlayer(), _event.getFrom(), _event.getTo(), _event);
    }

    private void refuseTrip(Player _player, Location _from, @Nullable Location _to, Cancellable _event)
    {
        if (_to == null || _from.getWorld().equals(_to.getWorld()) || m_mode.isCrossing(_player))
        {
            return;
        }
        if (m_mode.isInside(_player))
        {
            _event.setCancelled(true);
            m_messages.error(_player, HubMessage.BUILD_LEAVE_FIRST);
        }
        else if (m_mode.isBuildWorld(_to.getWorld()) && _player.getGameMode() != GameMode.SPECTATOR)
        {
            _event.setCancelled(true);
            m_messages.error(_player, HubMessage.BUILD_ENTER_FIRST);
        }
    }

    /**
     * Keep an item thrown into a portal.
     *
     * @param _event the trip of the item
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onEntityPortal(EntityPortalEvent _event)
    {
        if (m_mode.isBuildWorld(_event.getFrom().getWorld()))
        {
            _event.setCancelled(true);
        }
    }

    /**
     * Refuse the game modes that play. The spectator is useful to look at a build.
     *
     * @param _event the change
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onGameModeChange(PlayerGameModeChangeEvent _event)
    {
        boolean isPlaying = _event.getNewGameMode() == GameMode.SURVIVAL || _event.getNewGameMode() == GameMode.ADVENTURE;
        if (isPlaying && m_mode.isInside(_event.getPlayer()))
        {
            _event.setCancelled(true);
            m_messages.error(_event.getPlayer(), HubMessage.BUILD_LEAVE_FIRST);
        }
    }

    /**
     * Refuse the commands of the game.
     *
     * @param _event the command
     */
    @EventHandler(priority = EventPriority.LOWEST, ignoreCancelled = true)
    public void onCommand(PlayerCommandPreprocessEvent _event)
    {
        if (m_mode.isInside(_event.getPlayer()) && !m_commands.isAllowed(_event.getMessage()))
        {
            _event.setCancelled(true);
            m_messages.error(_event.getPlayer(), HubMessage.BUILD_COMMAND);
        }
    }

    /**
     * Keep the ender chests closed, because they are the same in every world.
     *
     * @param _event the inventory
     */
    @EventHandler(priority = EventPriority.LOW, ignoreCancelled = true)
    public void onOpen(InventoryOpenEvent _event)
    {
        if (_event.getInventory().getType() == InventoryType.ENDER_CHEST && _event.getPlayer() instanceof Player player
                && m_mode.isInside(player))
        {
            _event.setCancelled(true);
            m_messages.error(player, HubMessage.BUILD_ENDER_CHEST);
        }
    }

    /**
     * Refuse the damage that hurts even in creative mode, such as the void or /kill.
     *
     * @param _event the damage
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDamage(EntityDamageEvent _event)
    {
        refuseDeath(_event.getEntity(), _event);
    }

    /**
     * Remove a creature that a builder hits. It does not die, so it gives neither money, nor experience, nor loot.
     *
     * @param _event the damage, also from an arrow or an explosion of the builder
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onHitCreature(EntityDamageEvent _event)
    {
        if (_event.getEntity() instanceof Mob creature && _event.getDamageSource().getCausingEntity() instanceof Player player
                && m_mode.isInside(player))
        {
            _event.setCancelled(true);
            creature.remove();
        }
    }

    /**
     * Refuse a death without damage, which another plugin can cause.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.LOWEST)
    public void onDeath(PlayerDeathEvent _event)
    {
        refuseDeath(_event.getEntity(), _event);
    }

    private void refuseDeath(Entity _entity, Cancellable _event)
    {
        if (_entity instanceof Player player && m_mode.isInside(player))
        {
            _event.setCancelled(true);
        }
    }
}
