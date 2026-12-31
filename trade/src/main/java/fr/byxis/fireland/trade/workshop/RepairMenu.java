package fr.byxis.fireland.trade.workshop;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.trade.TradeMessage;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of the worn weapons of a player, where a click repairs one of them.
 */
public class RepairMenu
{
    private static final int ROWS = 6;

    private final WeaponRepairs m_repairs;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _repairs  the repair of the weapons
     * @param _messages the texts
     */
    public RepairMenu(WeaponRepairs _repairs, Messages _messages)
    {
        this.m_repairs = _repairs;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Open the menu.
     *
     * @param _player the player
     * @param _back   what the back button does
     */
    public void open(Player _player, Consumer<MenuClick> _back)
    {
        List<WornWeapon> weapons = m_repairs.wornWeapons(_player);
        Menu menu = new Menu(m_messages.text(_player, TradeMessage.REPAIR_TITLE), ROWS);
        if (weapons.isEmpty())
        {
            menu.set(Menu.ROW_SIZE * 2 + Menu.ROW_SIZE / 2, MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_player, TradeMessage.REPAIR_NOTHING))));
        }
        for (int index = 0; index < weapons.size(); index++)
        {
            menu.set(index, button(_player, weapons.get(index), _back));
        }
        m_layout.apply(menu, _player, _back);
        menu.open(_player);
    }

    private MenuButton button(Player _player, WornWeapon _weapon, Consumer<MenuClick> _back)
    {
        ItemStack icon = MenuIcon.withLines(_weapon.item(),
                m_messages.text(_player, TradeMessage.REPAIR_WEAR, number("wear", _weapon.wear())),
                m_messages.text(_player, TradeMessage.REPAIR_PRICE, number("price", _weapon.price())),
                m_messages.text(_player, TradeMessage.REPAIR_CLICK));
        return new MenuButton(icon, click -> clickWeapon(click.player(), _weapon, _back));
    }

    private void clickWeapon(Player _player, WornWeapon _weapon, Consumer<MenuClick> _back)
    {
        TagResolver price = number("price", _weapon.price());
        switch (m_repairs.repair(_player, _weapon))
        {
            case REPAIRED ->
            {
                Component name = _weapon.item().getItemMeta().displayName();
                m_messages.success(_player, TradeMessage.REPAIR_DONE, price,
                        Placeholder.component("item", name == null ? Component.translatable(_weapon.item()) : name));
            }
            case MISSING_SCRAP -> m_messages.error(_player, TradeMessage.REPAIR_MISSING_SCRAP, price);
            case CHANGED -> m_messages.error(_player, TradeMessage.REPAIR_CHANGED);
        }
        open(_player, _back);
    }
}
