package fr.byxis.fireland.progression.listener;

import io.lumine.mythic.bukkit.events.MythicMobDeathEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Listen to the deaths of the creatures of MythicMobs. It is created only when that plugin is there.
 */
public class CreatureKillListener implements Listener
{
    private final CreatureKills m_kills;

    /**
     * Create the listener.
     *
     * @param _kills counts the creatures
     */
    public CreatureKillListener(CreatureKills _kills)
    {
        this.m_kills = _kills;
    }

    /**
     * Reward the player who killed the creature.
     *
     * @param _event the death
     */
    @EventHandler
    public void onDeath(MythicMobDeathEvent _event)
    {
        if (_event.getKiller() instanceof Player player)
        {
            m_kills.count(player, _event.getMobType().getInternalName());
        }
    }
}
