package fr.byxis.fireland.survival.stealth;

import org.bukkit.Location;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.util.Vector;

/**
 * Remember what makes a player visible, and stop the monsters that neither see nor notice them.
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
     * Stop a monster that neither sees nor notices the player. A monster always answers the player who hits it.
     *
     * @param _event the choice of a target
     */
    @EventHandler(ignoreCancelled = true)
    public void onTarget(EntityTargetEvent _event)
    {
        if (_event.getTarget() instanceof Player player && _event.getEntity() instanceof Mob monster
                && m_monsters.contains(monster)
                && _event.getReason() != EntityTargetEvent.TargetReason.TARGET_ATTACKED_ENTITY
                && !m_rules.isNoticed(m_reader.read(player), player.getLocation().distance(monster.getLocation()))
                && !sees(monster, player))
        {
            _event.setCancelled(true);
        }
    }

    private boolean sees(Mob _monster, Player _player)
    {
        Location eyes = _monster.getEyeLocation();
        Vector toPlayer = _player.getEyeLocation().toVector().subtract(eyes.toVector());
        double angle = Math.toDegrees(eyes.getDirection().angle(toPlayer));
        double distance = _player.getLocation().distance(_monster.getLocation());
        return m_rules.isSeen(distance, angle, _player.isSneaking()) && _monster.hasLineOfSight(_player);
    }
}
