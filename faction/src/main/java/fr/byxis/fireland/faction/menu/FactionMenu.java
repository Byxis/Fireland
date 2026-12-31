package fr.byxis.fireland.faction.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionActions;
import fr.byxis.fireland.faction.FactionLevel;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.RoleName;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of a faction: its members, its treasury and its upgrades. The bunkers and the zones add their own buttons.
 */
public class FactionMenu
{
    private static final int ROWS = 6;
    private static final int LEAVE_SLOT = 8;
    private static final int ROLE_SLOT = 18;
    private static final int MEMBERS_SLOT = 26;
    private static final int MONEY_SLOT = 30;
    private static final int UPGRADES_SLOT = 35;
    private static final MenuCard MEMBERS_CARD = new MenuCard(0, 4, 2);
    private static final MenuCard ROLE_CARD = new MenuCard(4, 1, 2, 13);
    private static final MenuCard MONEY_CARD = new MenuCard(5, 4, 2);
    private static final MenuCard UPGRADES_CARD = new MenuCard(24, 3, 2);
    private static final MenuCard LEAVE_CARD = new MenuCard(39, 3, 1);
    private static final int MEMBERS_CENTER_X = 58;
    private static final int MEMBERS_Y = 21;
    private static final TextColor MEMBERS_COLOR = TextColor.color(0x3B2A1C);
    private static final int MONEY_CENTER_X = 132;
    private static final int MONEY_Y = 43;
    private static final TextColor MONEY_COLOR = TextColor.color(0xF2C860);
    private static final int STEP = 100;
    private static final int LARGE_STEP = 1000;

    private final Factions m_factions;
    private final FactionRules m_rules;
    private final FactionActions m_actions;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MembersMenu m_members;
    private final UpgradesMenu m_upgrades;
    private final Map<Integer, Button> m_buttons = new HashMap<>();

    /**
     * Create the menu.
     *
     * @param _factions the factions
     * @param _rules    the prices and the limits
     * @param _actions  what the buttons do
     * @param _texts    the texts
     */
    public FactionMenu(Factions _factions, FactionRules _rules, FactionActions _actions, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_actions = _actions;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
        this.m_members = new MembersMenu(_factions, _texts);
        this.m_upgrades = new UpgradesMenu(_factions, _rules, _actions, _texts);
    }

    /**
     * Add the button of another part of the factions, such as the bunkers.
     *
     * @param _slot   the place, which is free
     * @param _card   its card in the drawn menu
     * @param _button creates the button for a member and their faction
     */
    public void addButton(int _slot, MenuCard _card, BiFunction<Player, Faction, MenuButton> _button)
    {
        m_buttons.put(_slot, new Button(_card, _button));
    }

    /**
     * Show their faction to a player, or tell them that they have none.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        open(_player, null);
    }

    /**
     * Show their faction to a player who comes from another menu.
     *
     * @param _player the player
     * @param _back   opens the previous menu, or null if there is none
     */
    public void open(Player _player, @Nullable Consumer<MenuClick> _back)
    {
        Optional<Faction> found = m_factions.factionOf(_player.getUniqueId());
        if (found.isEmpty())
        {
            m_messages.error(_player, Refusal.NO_FACTION);
            return;
        }
        Faction faction = found.get();
        Menu menu = new Menu(m_messages.text(_player, FactionMessage.MENU_TITLE, FactionTexts.faction(faction)), ROWS,
                drawing(_player, faction));
        if (_back == null)
        {
            m_layout.apply(menu, _player);
        }
        else
        {
            m_layout.apply(menu, _player, _back);
        }
        Consumer<MenuClick> reopen = click -> open(click.player(), _back);
        menu.set(LEAVE_SLOT, LEAVE_CARD, leaveButton(_player, faction, reopen));
        menu.set(ROLE_SLOT, ROLE_CARD, roleButton(_player, faction));
        menu.set(MEMBERS_SLOT, MEMBERS_CARD, new MenuButton(membersIcon(_player, faction),
                click -> m_members.open(click.player(), reopen)));
        menu.set(MONEY_SLOT, MONEY_CARD, new MenuButton(moneyIcon(_player, faction), click ->
        {
            moveMoney(click);
            reopen.accept(click);
        }));
        menu.set(UPGRADES_SLOT, UPGRADES_CARD, new MenuButton(MenuIcon.of(Material.ANVIL,
                m_messages.text(_player, FactionMessage.MENU_UPGRADES)),
                click -> m_upgrades.open(click.player(), reopen)));
        m_buttons.forEach((slot, button) -> menu.set(slot, button.card(), button.create().apply(_player, faction)));
        menu.open(_player);
    }

    private MenuDrawing drawing(Player _player, Faction _faction)
    {
        String members = _faction.members().size() + "/" + m_rules.levelOf(_faction).members();
        return new MenuDrawing("faction", m_messages.languageOf(_player), List.of(
                MenuText.centered(MenuFont.TEXT, MEMBERS_CENTER_X, MEMBERS_Y, members, MEMBERS_COLOR),
                MenuText.centered(MenuFont.TEXT, MONEY_CENTER_X, MONEY_Y, _faction.money() + "$", MONEY_COLOR)));
    }

    private MenuButton leaveButton(Player _player, Faction _faction, Consumer<MenuClick> _reopen)
    {
        boolean isLeader = _faction.leader().equals(_player.getUniqueId());
        ItemStack icon = MenuIcon.of(Material.BARRIER, m_messages.text(_player,
                isLeader ? FactionMessage.MENU_DISBAND : FactionMessage.MENU_LEAVE));
        return new MenuButton(icon, click ->
        {
            click.player().closeInventory();
            if (isLeader)
            {
                m_actions.disband(click.player(), () -> _reopen.accept(click));
            }
            else
            {
                m_actions.leave(click.player());
            }
        });
    }

    private MenuButton roleButton(Player _player, Faction _faction)
    {
        Role role = _faction.roleOf(_player.getUniqueId()).orElseThrow();
        ItemStack icon = MenuIcon.of(Material.BOOK, m_messages.text(_player, FactionMessage.MENU_ROLE,
                Placeholder.component("role", m_messages.text(_player, new RoleName(role)))),
                m_messages.text(_player, FactionMessage.INFO_CREATED, FactionTexts.date(_faction.createdAt())));
        return MenuButton.decoration(icon, new MenuModel("rank_" + role.name().toLowerCase(Locale.ROOT)));
    }

    private ItemStack membersIcon(Player _player, Faction _faction)
    {
        Component name = m_messages.text(_player, FactionMessage.MENU_MEMBERS,
                number("members", _faction.members().size()),
                number("maximum", m_rules.levelOf(_faction).members()));
        return MenuIcon.head(_faction.leader(), name, m_messages.text(_player, FactionMessage.MENU_LEADER,
                m_texts.player(_faction.leader())));
    }

    private ItemStack moneyIcon(Player _player, Faction _faction)
    {
        FactionLevel level = m_rules.levelOf(_faction);
        return MenuIcon.of(Material.GOLD_INGOT, m_messages.text(_player, FactionMessage.MENU_MONEY,
                number("money", _faction.money()), number("maximum", level.money())),
                m_messages.text(_player, FactionMessage.MENU_DEPOSIT),
                m_messages.text(_player, FactionMessage.MENU_WITHDRAW));
    }

    private void moveMoney(MenuClick _click)
    {
        int amount = _click.type().isShiftClick() ? LARGE_STEP : STEP;
        if (_click.type().isLeftClick())
        {
            m_actions.deposit(_click.player(), amount);
        }
        else if (_click.type().isRightClick())
        {
            m_actions.withdraw(_click.player(), amount);
        }
    }

    /**
     * A button of another part of the factions.
     *
     * @param card   its card in the drawn menu
     * @param create creates the button for a member and their faction
     */
    private record Button(MenuCard card, BiFunction<Player, Faction, MenuButton> create)
    {
    }
}
