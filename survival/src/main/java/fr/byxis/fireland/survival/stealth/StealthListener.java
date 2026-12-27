package fr.byxis.fireland.survival.stealth;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import java.util.Optional;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/**
 * Remember what makes a player visible, and stop the monsters that do not notice them.
 */
public class StealthListener implements Listener
{
    private final Traces m_traces;
    private final StealthReader m_reader;
    private final StealthRules m_rules;
    private final Monsters m_monsters;

    /**
     * Create the listener.
     *
     * @param _traces   the last actions of the players
     * @param _reader   reads how well a player is hidden
     * @param _rules    the rules
     * @param _monsters tells which creatures are monsters
     */
    public StealthListener(Traces _traces, StealthReader _reader, StealthRules _rules, Monsters _monsters)
    {
        this.m_traces = _traces;
        this.m_reader = _reader;
        this.m_rules = _rules;
        this.m_monsters = _monsters;
    }

    /**
     * Remember that a player changed place. Turning the head does not count.
     *
     * @param _event the movement
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent _event)
    {
        if (_event.hasChangedPosition())
        {
            m_traces.leave(_event.getPlayer().getUniqueId(), Trace.MOVE);
        }
    }

    /**
     * Remember that a player ate or drank.
     *
     * @param _event the meal
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent _event)
    {
        m_traces.leave(_event.getPlayer().getUniqueId(), Trace.MEAL);
    }

    /**
     * Forget a player who leaves.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onQuit(PlayerQuitEvent _event)
    {
        m_traces.forget(_event.getPlayer().getUniqueId());
    }

    /**
     * Stop a monster that does not notice the player, and tell how the player moved near it. A monster always answers the player who
     * hits it.
     *
     * @param _event the choice of a target
     */
    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent _event)
    {
        if (_event.getTarget() instanceof Player player && m_monsters.contains(_event.getEntity())
                && _event.getReason() != EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY)
        {
            boolean isNoticed = m_rules.isNoticed(m_reader.read(player),
                    player.getLocation().distance(_event.getEntity().getLocation()));
            _event.setCancelled(!isNoticed);
            movementNear(player, isNoticed).ifPresent(deed -> new PlayerDeedEvent(player, deed).callEvent());
        }
    }

    private Optional<Deed> movementNear(Player _player, boolean _isNoticed)
    {
        if (_player.isSneaking())
        {
            return Optional.of(Deed.SNEAKED_NEAR_INFECTED);
        }
        if (_player.isSprinting())
        {
            return _isNoticed ? Optional.of(Deed.RAN_NEAR_INFECTED) : Optional.empty();
        }
        return m_traces.isFresh(_player.getUniqueId(), Trace.MOVE) ? Optional.of(Deed.WALKED_NEAR_INFECTED) : Optional.empty();
    }
}
