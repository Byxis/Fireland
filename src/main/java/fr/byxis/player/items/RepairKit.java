package fr.byxis.player.items;

import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.utilities.InGameUtilities;
import fr.byxis.fireland.utilities.PermissionUtilities;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

/**
 * The kit that repairs every weapon of the inventory with a right click.
 */
public class RepairKit implements Listener
{
    private static final String KIT = "weapon_repair_kit";
    private static final int COOLDOWN_TICKS = 20;

    private final ItemCatalog m_items;

    /**
     * Create the listener.
     *
     * @param _items
     *            recognizes the kit
     */
    public RepairKit(ItemCatalog _items)
    {
        this.m_items = _items;
    }

    /**
     * Use a kit.
     *
     * @param _event
     *            the click
     */
    @EventHandler
    public void onUse(PlayerInteractEvent _event)
    {
        ItemStack item = _event.getItem();
        Player player = _event.getPlayer();
        if (!_event.getAction().isRightClick() || _event.getHand() != EquipmentSlot.HAND
                || m_items.identify(item).filter(KIT::equals).isEmpty() || player.hasCooldown(item.getType()))
        {
            return;
        }
        player.setCooldown(item.getType(), COOLDOWN_TICKS);
        PermissionUtilities.commandExecutor(player, "wm repair " + player.getName() + " INVENTORY", "*");
        item.subtract();
        InGameUtilities.playWorldSound(player.getLocation(), Sound.BLOCK_ANVIL_DESTROY, SoundCategory.PLAYERS, 1, 2f);
    }
}
