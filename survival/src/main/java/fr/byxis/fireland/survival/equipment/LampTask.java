package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import java.time.Duration;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * Use the battery of the lamps that are on, only in the hands of the players. Run it on the main thread, every second.
 */
class LampTask
{
    /** How often the task runs. */
    static final long PERIOD_TICKS = 20;

    private static final List<EquipmentSlot> HANDS = List.of(EquipmentSlot.HAND, EquipmentSlot.OFF_HAND);

    private final ItemCatalog m_items;
    private final double m_lossPerSecond;

    LampTask(ItemCatalog _items, Duration _fullBattery)
    {
        this.m_items = _items;
        this.m_lossPerSecond = Durability.FULL / _fullBattery.toSeconds();
    }

    void run(Collection<? extends Player> _players)
    {
        for (Player player : _players)
        {
            for (EquipmentSlot hand : HANDS)
            {
                ItemStack item = player.getInventory().getItem(hand);
                if (Lamp.isOn(item, m_items))
                {
                    player.getInventory().setItem(hand, Lamp.drain(item, m_lossPerSecond));
                }
            }
        }
    }
}
