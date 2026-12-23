package fr.byxis.fireland.nest.listener;

import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.nest.expedition.Exits;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bukkit.damage.DamageSource;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerKickEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Follows the members who die, disconnect or leave the world of the nests.
 */
public class PresenceListener implements Listener
{
    private static final Set<PlayerKickEvent.Cause> SENT_AWAY = Set.of(PlayerKickEvent.Cause.KICK_COMMAND,
            PlayerKickEvent.Cause.PLUGIN, PlayerKickEvent.Cause.BANNED, PlayerKickEvent.Cause.IP_BANNED,
            PlayerKickEvent.Cause.WHITELIST, PlayerKickEvent.Cause.RESTART_COMMAND);

    private final Set<UUID> m_sentAway = new HashSet<>();
    private final ExpeditionService m_expeditions;
    private final Exits m_exits;
    private final NestWorld m_world;
    private final NestLinks m_links;

    /**
     * Create the listener.
     *
     * @param _expeditions the groups
     * @param _exits       tells who just left a nest
     * @param _world       the world of the nests
     * @param _links       gives the respawn points
     */
    public PresenceListener(ExpeditionService _expeditions, Exits _exits, NestWorld _world, NestLinks _links)
    {
        this.m_expeditions = _expeditions;
        this.m_exits = _exits;
        this.m_world = _world;
        this.m_links = _links;
    }

    /**
     * Keep the inventory if the difficulty forgives the death.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Optional<Expedition> group = m_expeditions.of(_event.getPlayer().getUniqueId());
        if (group.filter(Expedition::keepsInventory).isPresent())
        {
            _event.setKeepInventory(true);
            _event.getDrops().clear();
        }
    }

    /**
     * Remove a dead member. A death that another plugin cancelled does not count.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void afterDeath(PlayerDeathEvent _event)
    {
        m_expeditions.remove(_event.getPlayer());
    }

    /**
     * Remember a player sent away by the staff or by a restart. A player can cause every other kick, for example with a second
     * connection to the same account.
     *
     * @param _event the kick
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onKick(PlayerKickEvent _event)
    {
        if (SENT_AWAY.contains(_event.getCause()))
        {
            m_sentAway.add(_event.getPlayer().getUniqueId());
        }
    }

    /**
     * Kill a member who disconnects during the expedition, so nobody flees with their inventory. A member sent away
     * by the staff, who is not fighting or who works for the staff is only brought back to the entrance.
     *
     * @param _event the player who leaves
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        Player player = _event.getPlayer();
        boolean isInProgress = m_expeditions.of(player.getUniqueId()).filter(Expedition::isInProgress).isPresent();
        boolean isSentAway = m_sentAway.remove(player.getUniqueId());
        if (isInProgress && !isSentAway && !player.getGameMode().isInvulnerable())
        {
            player.setHealth(0);
            m_expeditions.remove(player);
        }
        else
        {
            m_expeditions.bringBack(player);
        }
    }

    /**
     * Send a player who appears in the world of the nests to their respawn point, because their group is gone.
     *
     * @param _event the player who joins
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        Player player = _event.getPlayer();
        if (player.getWorld().equals(m_world.get()) && !player.getGameMode().isInvulnerable() && !player.isDead())
        {
            player.teleport(m_links.respawnOf().apply(player));
        }
    }

    /**
     * Remove a member who left the world in another way, such as a command.
     *
     * @param _event the player who is in another world
     */
    @EventHandler
    public void onWorldChange(PlayerChangedWorldEvent _event)
    {
        if (_event.getFrom().equals(m_world.get()))
        {
            m_expeditions.remove(_event.getPlayer());
        }
    }

    /**
     * Never save an item on the ground, so what a group left disappears with its rooms.
     *
     * @param _event the item
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onItem(ItemSpawnEvent _event)
    {
        if (_event.getEntity().getWorld().equals(m_world.get()))
        {
            _event.getEntity().setPersistent(false);
        }
    }

    /**
     * Protect a player who has just left a nest, who cannot attack either.
     *
     * @param _event the damage
     */
    @EventHandler(ignoreCancelled = true)
    public void onDamage(EntityDamageEvent _event)
    {
        DamageSource source = _event.getDamageSource();
        if (isProtected(_event.getEntity()) || isProtected(source.getCausingEntity()))
        {
            _event.setCancelled(true);
        }
    }

    private boolean isProtected(Entity _entity)
    {
        return _entity instanceof Player player && m_exits.isProtected(player.getUniqueId());
    }
}
