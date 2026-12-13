package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.CreatureKills;
import fr.byxis.fireland.analytics.fact.FactPosition;
import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Count the creatures of MythicMobs that the players kill. This class needs the MythicMobs plugin.
 */
public class CreatureListener implements Listener
{
    private final CreatureKills m_kills;

    /**
     * Create the listener.
     *
     * @param _kills counts the kills
     */
    public CreatureListener(CreatureKills _kills)
    {
        this.m_kills = _kills;
    }

    /**
     * Count a creature, if a player killed it.
     *
     * @param _event the death of the creature
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onCreatureDeath(MythicMobDeathEvent _event)
    {
        if (_event.getKiller() instanceof Player player)
        {
            m_kills.add(player.getUniqueId(), _event.getMobType().getInternalName(), FactPosition.of(player.getLocation()));
        }
    }
}
