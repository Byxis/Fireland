package fr.byxis.fireland.items.loot;

import com.codisimus.plugins.phatloots.PhatLoots;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Save which chests were looted together with the inventories. PhatLoots alone writes them once a day, so a crash would let
 * the players loot the same chests again and keep what they had found.
 */
public class LootTimesListener implements Listener
{
    /**
     * Save the looted chests.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        PhatLoots.saveLootTimes();
    }
}
