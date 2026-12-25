package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.CoreMessage;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of the steward, which leads to the menus of the modules. A player with the resource pack sees it drawn, and any
 * other player sees a plain chest with the same buttons.
 */
public class MainMenu
{
    private static final int ROWS = 5;
    private static final float SOUND_PITCH = 2;

    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final List<MenuEntry> m_entries;
    private final Predicate<Player> m_hasPack;
    private final Function<Player, MenuFigures> m_figures;
    private final Function<Component, ItemStack> m_invisibleIcon;

    /**
     * Create the menu.
     *
     * @param _messages      the texts
     * @param _entries       the buttons
     * @param _hasPack       tells if a player loaded the resource pack
     * @param _figures       reads the numbers of a player
     * @param _invisibleIcon makes the icon under the drawing, from its name
     */
    public MainMenu(Messages _messages, List<MenuEntry> _entries, Predicate<Player> _hasPack,
                    Function<Player, MenuFigures> _figures, Function<Component, ItemStack> _invisibleIcon)
    {
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_entries = List.copyOf(_entries);
        this.m_hasPack = _hasPack;
        this.m_figures = _figures;
        this.m_invisibleIcon = _invisibleIcon;
    }

    /**
     * Show the menu.
     *
     * @param _player who reads it
     */
    public void open(Player _player)
    {
        Menu menu = m_hasPack.test(_player) ? drawn(_player) : plain(_player);
        menu.open(_player);
        _player.playSound(_player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.BLOCKS, 1, SOUND_PITCH);
    }

    private Menu plain(Player _player)
    {
        Menu menu = new Menu(m_messages.text(_player, HubMessage.MENU_TITLE), ROWS);
        m_layout.apply(menu, _player);
        for (MenuEntry entry : m_entries)
        {
            menu.set(entry.slot(), new MenuButton(entry.icon().apply(_player, m_messages.text(_player, entry.name())),
                    click -> entry.action().accept(click.player())));
        }
        return menu;
    }

    private Menu drawn(Player _player)
    {
        Menu menu = new Menu(DrawnTitle.of(m_messages.languageOf(_player), m_figures.apply(_player)), ROWS);
        for (MenuEntry entry : m_entries)
        {
            MenuButton button = new MenuButton(m_invisibleIcon.apply(m_messages.text(_player, entry.name())),
                    click -> entry.action().accept(click.player()));
            entry.card().slots().forEach(slot -> menu.set(slot, button));
        }
        menu.set(menu.size() - 1, new MenuButton(m_invisibleIcon.apply(m_messages.text(_player, CoreMessage.MENU_CLOSE)),
                click -> click.player().closeInventory()));
        return menu;
    }
}
