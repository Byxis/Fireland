package fr.byxis.fireland.hub.menu;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.util.List;
import java.util.function.Function;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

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
    private final Function<Player, MenuFigures> m_figures;

    /**
     * Create the menu.
     *
     * @param _messages the texts
     * @param _entries  the buttons
     * @param _figures  reads the numbers of a player
     */
    public MainMenu(Messages _messages, List<MenuEntry> _entries, Function<Player, MenuFigures> _figures)
    {
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_entries = List.copyOf(_entries);
        this.m_figures = _figures;
    }

    /**
     * Show the menu.
     *
     * @param _player who reads it
     */
    public void open(Player _player)
    {
        Menu menu = new Menu(m_messages.text(_player, HubMessage.MENU_TITLE), ROWS,
                title -> MainMenuDrawing.of(m_messages.languageOf(_player), m_figures.apply(_player)));
        m_layout.apply(menu, _player);
        for (MenuEntry entry : m_entries)
        {
            menu.set(entry.slot(), entry.card(), new MenuButton(
                    entry.icon().apply(_player, m_messages.text(_player, entry.name())),
                    click -> entry.action().accept(click.player())));
        }
        menu.open(_player);
        _player.playSound(_player.getLocation(), Sound.UI_BUTTON_CLICK, SoundCategory.BLOCKS, 1, SOUND_PITCH);
    }
}
