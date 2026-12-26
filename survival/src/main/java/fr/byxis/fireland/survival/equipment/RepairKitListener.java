package fr.byxis.fireland.survival.equipment;

import fr.byxis.fireland.items.ItemCatalog;
import java.util.function.Consumer;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Repair every weapon of the inventory with one kit.
 */
public class RepairKitListener implements Listener
{
    private static final String ID = "weapon_repair_kit";
    private static final int COOLDOWN_TICKS = 20;

    private final ItemCatalog m_items;
    private final Consumer<Player> m_repair;

    /**
     * Create the listener.
     *
     * @param _items  recognizes the kit
     * @param _repair repairs the weapons of a player
     */
    public RepairKitListener(ItemCatalog _items, Consumer<Player> _repair)
    {
        this.m_items = _items;
        this.m_repair = _repair;
    }

    /**
     * Use a kit.
     *
     * @param _event the click
     */
    @EventHandler
    public void onUse(PlayerInteractEvent _event)
    {
        ItemUse.of(_event, m_items, ID).filter(use -> !use.player().hasCooldown(use.item().getType())).ifPresent(use ->
        {
            Player player = use.player();
            ItemStack kit = use.item();
            player.setCooldown(kit.getType(), COOLDOWN_TICKS);
            m_repair.accept(player);
            use.replace(kit.subtract());
            player.getWorld().playSound(player.getLocation(), Sound.BLOCK_ANVIL_DESTROY, SoundCategory.PLAYERS, 1, 2);
        });
    }
}
