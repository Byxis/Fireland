package fr.byxis.fireland.faction.bunker.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.bunker.Bunker;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerLevel;
import fr.byxis.fireland.faction.bunker.BunkerMachines;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerRules;
import fr.byxis.fireland.faction.bunker.Bunkers;
import fr.byxis.fireland.faction.bunker.Product;
import fr.byxis.fireland.faction.bunker.Visits;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The menu of a bunker, opened from inside: leave, upgrade, change the look, invite.
 */
public class BunkerMenu
{
    private static final int ROWS = 4;
    private static final int LEAVE_SLOT = 10;
    private static final int UPGRADE_SLOT = 12;
    private static final int SKINS_SLOT = 14;
    private static final int INVITE_SLOT = 16;
    private static final MenuCard UPGRADE_CARD = new MenuCard(0, 3, 3);
    private static final MenuCard SKINS_CARD = new MenuCard(3, 3, 3);
    private static final MenuCard INVITE_CARD = new MenuCard(6, 3, 2);
    private static final MenuCard LEAVE_CARD = new MenuCard(24, 3, 1);

    private final Factions m_factions;
    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final BunkerMachines m_machines;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final SkinMenu m_skins;
    private final InviteMenu m_invite;

    /**
     * Create the menu.
     *
     * @param _factions the factions
     * @param _bunkers  the bunkers
     * @param _rules    the levels
     * @param _visits   who is inside
     * @param _actions  what the buttons do
     * @param _machines names the products
     * @param _skins    the menu of the looks
     * @param _texts    the texts
     */
    public BunkerMenu(Factions _factions, Bunkers _bunkers, BunkerRules _rules, Visits _visits, BunkerActions _actions,
            BunkerMachines _machines, SkinMenu _skins, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_machines = _machines;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
        this.m_skins = _skins;
        this.m_invite = new InviteMenu(_visits, _actions, _texts);
    }

    /**
     * Show the bunker where a player is.
     *
     * @param _player the player
     */
    public void open(Player _player)
    {
        m_visits.visitOf(_player).ifPresent(visit ->
        {
            Faction faction = m_factions.find(visit.faction()).orElseThrow();
            Bunker bunker = m_bunkers.find(visit.faction()).orElseThrow();
            Menu menu = new Menu(m_messages.text(_player, BunkerMessage.MENU_TITLE, FactionTexts.faction(faction),
                    number("level", bunker.level())), ROWS,
                    new MenuDrawing("bunker", m_messages.languageOf(_player), List.of()));
            m_layout.apply(menu, _player);
            Consumer<MenuClick> reopen = click -> open(click.player());
            menu.set(LEAVE_SLOT, LEAVE_CARD, new MenuButton(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_player, BunkerMessage.MENU_LEAVE)), click ->
            {
                click.player().closeInventory();
                m_actions.leave(click.player());
            }));
            menu.set(UPGRADE_SLOT, UPGRADE_CARD, upgradeButton(_player, faction, bunker, reopen));
            menu.set(SKINS_SLOT, SKINS_CARD, forRole(_player, faction, Role.LEADER, Material.RABBIT_HIDE, BunkerMessage.MENU_SKINS,
                    BunkerMessage.MENU_LEADER, player -> m_skins.open(player, reopen)));
            menu.set(INVITE_SLOT, INVITE_CARD, forRole(_player, faction, Role.MODERATOR, Material.MAP, BunkerMessage.MENU_INVITE,
                    BunkerMessage.MENU_MODERATOR, player -> m_invite.open(player, 0, reopen)));
            menu.open(_player);
        });
    }

    private MenuButton forRole(Player _player, Faction _faction, Role _role, Material _icon, BunkerMessage _name,
            BunkerMessage _condition, Consumer<Player> _action)
    {
        Component name = m_messages.text(_player, _name);
        return hasRole(_faction, _player.getUniqueId(), _role)
                ? new MenuButton(MenuIcon.of(_icon, name), click -> _action.accept(click.player()))
                : MenuButton.decoration(MenuIcon.of(_icon, name, m_messages.text(_player, _condition)), MenuModel.LOCK);
    }

    private MenuButton upgradeButton(Player _player, Faction _faction, Bunker _bunker, Consumer<MenuClick> _reopen)
    {
        Optional<BunkerLevel> next = m_rules.nextLevelOf(_bunker);
        if (next.isEmpty())
        {
            return MenuButton.decoration(MenuIcon.of(Material.ANVIL,
                    m_messages.text(_player, BunkerMessage.UPGRADE_LAST)), MenuModel.DONE);
        }
        List<Component> lines = describe(_player, _faction, _bunker, next.get());
        boolean isLeader = hasRole(_faction, _player.getUniqueId(), Role.LEADER);
        if (!isLeader)
        {
            lines.add(m_messages.text(_player, BunkerMessage.MENU_LEADER));
        }
        ItemStack icon = MenuIcon.of(Material.ANVIL,
                m_messages.text(_player, BunkerMessage.UPGRADE, number("level", next.get().number())),
                lines.toArray(Component[]::new));
        return isLeader
                ? new MenuButton(icon, click ->
                {
                    click.player().closeInventory();
                    m_actions.upgrade(click.player(), () -> _reopen.accept(click));
                })
                : MenuButton.decoration(icon, MenuModel.LOCK);
    }

    private List<Component> describe(Player _player, Faction _faction, Bunker _bunker, BunkerLevel _next)
    {
        List<Component> lines = new ArrayList<>();
        lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_FACTION, number("level", _next.factionLevel())));
        lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_MONEY, number("money", _faction.money()),
                number("price", _next.money())));
        if (_next.tokens() > 0)
        {
            lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_TOKENS, number("tokens", _next.tokens())));
        }
        int prices = lines.size();
        int chests = m_rules.levelOf(_bunker).chests();
        if (chests < _next.chests())
        {
            lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_CHESTS, number("before", chests),
                    number("after", _next.chests())));
        }
        for (Product product : m_rules.products())
        {
            int before = product.quantityAt(_bunker.level());
            int after = product.quantityAt(_next.number());
            if (before < after)
            {
                lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_PRODUCT, number("before", before),
                        number("after", after), number("days", product.days()),
                        Placeholder.component("item", m_machines.nameOf(product))));
            }
        }
        if (lines.size() == prices)
        {
            lines.add(m_messages.text(_player, BunkerMessage.UPGRADE_LOOK));
        }
        return lines;
    }

    private static boolean hasRole(Faction _faction, UUID _player, Role _role)
    {
        return _faction.roleOf(_player).filter(role -> role.isAtLeast(_role)).isPresent();
    }
}
