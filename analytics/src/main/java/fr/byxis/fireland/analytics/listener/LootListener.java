package fr.byxis.fireland.analytics.listener;

import com.codisimus.plugins.phatloots.events.PlayerLootEvent;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Record each PhatLoot that a player takes, whether it is a chest, a corpse, a garbage can or a zombie.
 * This class needs the PhatLoots plugin.
 */
public class LootListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public LootListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record the name of the loot at the place of the player.
     *
     * @param _event the loot
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLootTaken(PlayerLootEvent _event)
    {
        m_facts.record(PlayerFactType.LOOT_TAKEN, _event.getLooter(), _event.getPhatLoot().getName());
    }
}
