package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.world.stash.StashDugEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Keep where the stashes are dug, and what they hid.
 */
public class StashFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public StashFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a stash.
     *
     * @param _event the dug stash
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onStashDug(StashDugEvent _event)
    {
        m_facts.record(StashFactType.STASH_DUG, _event.getPlayer(), _event.getFind());
    }
}
