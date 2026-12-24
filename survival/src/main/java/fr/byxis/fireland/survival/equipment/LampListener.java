package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.util.Set;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Turn the lamps on and off with a right click, and refill what works with a battery.
 */
public class LampListener implements Listener
{
    private static final String BATTERY = "battery";
    private static final String CLICK_SOUND = "minecraft:gun.torch.click";
    private static final float CLICK_VOLUME = 0.1f;
    private static final int DELAY_TICKS = 20;

    private final ItemCatalog m_items;
    private final Set<String> m_rechargeable;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items        recognizes the objects
     * @param _rechargeable the identifiers of the items that a battery refills
     * @param _messages     the texts
     */
    public LampListener(ItemCatalog _items, Set<String> _rechargeable, Messages _messages)
    {
        this.m_items = _items;
        this.m_rechargeable = Set.copyOf(_rechargeable);
        this.m_messages = _messages;
    }

    /**
     * Turn a lamp on or off, once a second at most.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent _event)
    {
        ItemUse.of(_event, m_items, Lamp.ID).filter(use -> !use.player().hasCooldown(use.item().getType())).ifPresent(use ->
        {
            Player player = use.player();
            ItemStack lamp = Lamp.toggle(use.item());
            use.replace(lamp);
            player.setCooldown(lamp.getType(), DELAY_TICKS);
            player.getWorld().playSound(player.getLocation(), CLICK_SOUND, SoundCategory.PLAYERS, CLICK_VOLUME, 1);
            if (Durability.of(lamp) <= 0)
            {
                m_messages.info(player, SurvivalMessage.LAMP_EMPTY);
            }
        });
    }

    /**
     * Refill an item when a player clicks on it with a battery.
     *
     * @param _event the click in an inventory
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onRecharge(InventoryClickEvent _event)
    {
        ItemStack item = _event.getCurrentItem();
        if (_event.getAction() != InventoryAction.SWAP_WITH_CURSOR
                || m_items.identify(_event.getCursor()).filter(BATTERY::equals).isEmpty()
                || m_items.identify(item).filter(m_rechargeable::contains).isEmpty())
        {
            return;
        }
        _event.setCancelled(true);
        if (Durability.of(item) < Durability.FULL)
        {
            Durability.set(item, Durability.FULL);
            _event.setCurrentItem(item);
            _event.getWhoClicked().setItemOnCursor(_event.getCursor().asQuantity(_event.getCursor().getAmount() - 1));
        }
    }
}
