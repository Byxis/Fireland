package fr.byxis.analytics.events;

import fr.byxis.analytics.DataCollector;
import fr.byxis.analytics.LogEntry;
import fr.byxis.analytics.LogType;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Record player deaths, and the kill of the player who caused them.
 */
public class PlayerDeath implements Listener
{
    private final DataCollector m_dataCollector;

    /**
     * Create the listener.
     *
     * @param _dataCollector where the events are recorded
     */
    public PlayerDeath(DataCollector _dataCollector)
    {
        this.m_dataCollector = _dataCollector;
    }

    /**
     * Record a death at the victim's location and, when another player killed them,
     * a kill at the killer's location.
     *
     * @param _event the death event
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent _event)
    {
        Player victim = _event.getEntity();
        m_dataCollector.logEvent(LogEntry.forPlayer(victim, LogType.PLAYER_DEATH));

        Player killer = victim.getKiller();
        if (killer != null && !killer.getUniqueId().equals(victim.getUniqueId()))
        {
            m_dataCollector.logEvent(LogEntry.forPlayer(killer, LogType.PLAYER_KILL));
        }
    }
}
