package fr.byxis.fireland.core.menu;

import org.bukkit.inventory.InventoryHolder;

/**
 * A chest of the plugin that holds real items, and not buttons. For a player with the resource pack,
 * {@link MenuListener} draws a metal case behind the items. It never blocks them.
 */
public interface MenuStorage extends InventoryHolder
{
}
