package fr.byxis.fireland.analytics.listener;

import com.codisimus.plugins.phatloots.events.PlayerLootEvent;
import fr.byxis.fireland.analytics.fact.ItemNames;
import fr.byxis.fireland.analytics.fact.PlayerFactType;
import java.math.BigDecimal;
import fr.byxis.fireland.analytics.fact.PlayerFacts;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Record each PhatLoot that a player takes, whether it is a chest, a corpse, a garbage can or a zombie.
 * This class needs the PhatLoots plugin.
 */
public class LootListener implements Listener
{
    private final PlayerFacts m_facts;
    private final ItemNames m_items;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     * @param _items names the items found
     */
    public LootListener(PlayerFacts _facts, ItemNames _items)
    {
        this.m_facts = _facts;
        this.m_items = _items;
    }

    /**
     * Record the name of the loot, then each item found, at the place of the player.
     *
     * @param _event the loot
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLootTaken(PlayerLootEvent _event)
    {
        Player looter = _event.getLooter();
        m_facts.record(PlayerFactType.LOOT_TAKEN, looter, _event.getPhatLoot().getName());
        for (ItemStack item : _event.getItemList())
        {
            m_facts.record(PlayerFactType.LOOT_ITEM, looter, m_items.name(item), BigDecimal.valueOf(item.getAmount()));
        }
    }
}
