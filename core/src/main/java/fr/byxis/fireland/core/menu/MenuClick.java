package fr.byxis.fireland.core.menu;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;

/**
 * A click on a button.
 *
 * @param player who clicked
 * @param type   the kind of click, which is always a left or a right one, with or without the shift key
 */
public record MenuClick(Player player, ClickType type)
{
}
