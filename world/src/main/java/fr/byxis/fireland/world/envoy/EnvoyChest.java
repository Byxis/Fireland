package fr.byxis.fireland.world.envoy;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

/**
 * The inventory of a drop, the same one for everybody.
 */
class EnvoyChest implements InventoryHolder
{
    static final int SIZE = 27;

    private final Inventory m_inventory;

    EnvoyChest(Component _title)
    {
        this.m_inventory = Bukkit.createInventory(this, SIZE, _title);
    }

    @Override
    public Inventory getInventory()
    {
        return m_inventory;
    }
}
