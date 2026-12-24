package fr.byxis.fireland.faction.bunker.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.bunker.Bunker;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerRefusal;
import fr.byxis.fireland.faction.bunker.BunkerRules;
import fr.byxis.fireland.faction.bunker.Bunkers;
import fr.byxis.fireland.faction.bunker.Visits;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The list of the chests of a bunker, with the ones that the next levels open.
 */
public class ChestMenu
{
    private static final int CHESTS_IN_ROW = 5;
    private static final int FIRST_COLUMN = 2;
    private static final MenuModel CHEST_OPEN = new MenuModel("chest_open");
    private static final MenuModel CHEST_LOCKED = new MenuModel("chest_locked");

    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _bunkers  the bunkers
     * @param _rules    how many chests each level opens
     * @param _visits   who is inside
     * @param _actions  what the buttons do
     * @param _messages the texts
     */
    public ChestMenu(Bunkers _bunkers, BunkerRules _rules, Visits _visits, BunkerActions _actions, Messages _messages)
    {
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the chests of the bunker where a player is.
     *
     * @param _player the member, or the staff
     */
    public void open(Player _player)
    {
        if (!m_actions.canUseChests(_player))
        {
            m_actions.refuse(_player, BunkerRefusal.VISITOR);
            return;
        }
        m_visits.visitOf(_player).flatMap(visit -> m_bunkers.find(visit.faction()))
                .ifPresent(bunker -> open(_player, bunker));
    }

    private void open(Player _player, Bunker _bunker)
    {
        int rows = Math.ceilDiv(m_rules.lastLevel().chests(), CHESTS_IN_ROW);
        Menu menu = new Menu(m_messages.text(_player, BunkerMessage.CHESTS_TITLE), rows + 1);
        m_layout.apply(menu, _player);
        for (int number = 1; number <= m_rules.lastLevel().chests(); number++)
        {
            int index = number - 1;
            menu.set(index / CHESTS_IN_ROW * Menu.ROW_SIZE + FIRST_COLUMN + index % CHESTS_IN_ROW,
                    button(_player, _bunker, number));
        }
        menu.open(_player);
    }

    private MenuButton button(Player _player, Bunker _bunker, int _number)
    {
        if (_number > m_rules.levelOf(_bunker).chests())
        {
            return MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_player, BunkerMessage.CHEST, number("number", _number)),
                    m_messages.text(_player, BunkerMessage.CHEST_CLOSED,
                            number("level", m_rules.levelOfChest(_number)))), CHEST_LOCKED);
        }
        return new MenuButton(MenuIcon.of(Material.CHEST,
                m_messages.text(_player, BunkerMessage.CHEST, number("number", _number))),
                click -> m_actions.openChest(click.player(), _number), CHEST_OPEN);
    }
}
