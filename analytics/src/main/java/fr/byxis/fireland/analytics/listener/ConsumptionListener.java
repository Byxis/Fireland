package fr.byxis.fireland.analytics.listener;

import fr.byxis.fireland.analytics.fact.ItemNames;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerItemConsumeEvent;

/**
 * Record what the players eat and drink. The remedies of the survival module are recorded by that module.
 */
public class ConsumptionListener implements Listener
{
    private final PlayerFacts m_facts;
    private final ItemNames m_items;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     * @param _items names the items
     */
    public ConsumptionListener(PlayerFacts _facts, ItemNames _items)
    {
        this.m_facts = _facts;
        this.m_items = _items;
    }

    /**
     * Record the item, at the place of the player.
     *
     * @param _event the item eaten or drunk
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onConsume(PlayerItemConsumeEvent _event)
    {
        m_facts.record(PlayerFactType.ITEM_CONSUMED, _event.getPlayer(), m_items.name(_event.getItem()));
    }
}
