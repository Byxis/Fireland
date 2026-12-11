package fr.byxis.analytics.events;

import fr.byxis.analytics.DataCollector;
import fr.byxis.analytics.LogEntry;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import java.sql.Timestamp;

public class PlayerDeath implements Listener
{
    private DataCollector m_dataCollector;

    public PlayerDeath(DataCollector _dataCollector)
    {
        this.m_dataCollector = _dataCollector;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent _event)
    {
        LogEntry deathEntry = new LogEntry(
                _event.getEntity().getUniqueId(),
                _event.getEntity().getLocation(),
                fr.byxis.analytics.LogType.PLAYER_DEATH,
                new Timestamp(System.currentTimeMillis())
        );
        m_dataCollector.logEvent(deathEntry);

        Player killer = _event.getEntity().getKiller();
        if (killer != null && !killer.getUniqueId().equals(_event.getEntity().getUniqueId()))
        {
            LogEntry killEntry = new LogEntry(
                    killer.getUniqueId(),
                    killer.getLocation(),
                    fr.byxis.analytics.LogType.PLAYER_KILL,
                    new Timestamp(System.currentTimeMillis())
            );
            m_dataCollector.logEvent(killEntry);
        }
    }
}
