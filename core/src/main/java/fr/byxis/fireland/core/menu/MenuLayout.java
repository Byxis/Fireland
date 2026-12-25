package fr.byxis.fireland.core.menu;

import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Messages;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Give every menu the same last row: a border, a button to close and, if there is a previous menu, a button to go back.
 */
public class MenuLayout
{
    private final Messages m_messages;

    /**
     * Create the layout.
     *
     * @param _messages the texts
     */
    public MenuLayout(Messages _messages)
    {
        this.m_messages = _messages;
    }

    /**
     * Fill the last row of a menu that has no previous menu.
     *
     * @param _menu   the menu
     * @param _player who reads it, which gives the language
     */
    public void apply(Menu _menu, Player _player)
    {
        int first = _menu.size() - Menu.ROW_SIZE;
        int last = _menu.size() - 1;
        ItemStack pane = MenuIcon.of(Material.WHITE_STAINED_GLASS_PANE, Component.empty());
        pane.editMeta(meta -> meta.setHideTooltip(true));
        MenuButton border = new MenuButton(pane, click ->
        {
        }, MenuModel.EMPTY);
        for (int slot = first; slot < last; slot++)
        {
            _menu.set(slot, border);
        }
        Component close = m_messages.text(_player, CoreMessage.MENU_CLOSE);
        _menu.set(last, new MenuButton(MenuIcon.of(Material.RED_STAINED_GLASS_PANE, close),
                click -> click.player().closeInventory(), MenuModel.CLOSE));
    }

    /**
     * Fill the last row of a menu that was opened from another one.
     *
     * @param _menu   the menu
     * @param _player who reads it, which gives the language
     * @param _back   opens the previous menu
     */
    public void apply(Menu _menu, Player _player, Consumer<MenuClick> _back)
    {
        apply(_menu, _player);
        Component back = m_messages.text(_player, CoreMessage.MENU_BACK);
        _menu.set(_menu.size() - Menu.ROW_SIZE, new MenuButton(MenuIcon.of(Material.ARROW, back), _back, MenuModel.BACK));
    }
}
