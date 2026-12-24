package fr.byxis.fireland.faction.bunker.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.bunker.Bunker;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerMachines;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerRefusal;
import fr.byxis.fireland.faction.bunker.BunkerRules;
import fr.byxis.fireland.faction.bunker.Bunkers;
import fr.byxis.fireland.faction.bunker.Machine;
import fr.byxis.fireland.faction.bunker.Product;
import fr.byxis.fireland.faction.bunker.Visits;
import fr.byxis.fireland.items.ItemCatalog;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * What a machine of a bunker made, for the members.
 */
public class MachineMenu
{
    private static final int ROWS = 4;
    private static final List<List<Integer>> SLOTS = List.of(List.of(), List.of(13), List.of(11, 15), List.of(11, 13, 15));

    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final BunkerMachines m_machines;
    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final ItemCatalog m_items;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _bunkers  the bunkers
     * @param _rules    what the machines make
     * @param _machines counts what they hold
     * @param _visits   who is inside
     * @param _actions  what the buttons do
     * @param _items    creates the icons
     * @param _messages the texts
     */
    public MachineMenu(Bunkers _bunkers, BunkerRules _rules, BunkerMachines _machines, Visits _visits,
            BunkerActions _actions, ItemCatalog _items, Messages _messages)
    {
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_machines = _machines;
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_items = _items;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show a machine to a player who clicks on it.
     *
     * @param _player  the player
     * @param _machine the machine
     */
    public void open(Player _player, Machine _machine)
    {
        Optional<Bunker> found = m_visits.ownBunkerOf(_player).flatMap(faction -> m_bunkers.find(faction.id()));
        if (found.isEmpty())
        {
            m_actions.refuse(_player, BunkerRefusal.VISITOR);
            return;
        }
        Menu menu = new Menu(m_messages.text(_player, titleOf(_machine)), ROWS, new MenuDrawing(
                _machine.name().toLowerCase(Locale.ROOT), m_messages.languageOf(_player), List.of()));
        m_layout.apply(menu, _player);
        List<Product> products = m_rules.productsOf(_machine);
        for (int index = 0; index < products.size(); index++)
        {
            int slot = products.size() < SLOTS.size() ? SLOTS.get(products.size()).get(index) : index;
            menu.set(slot, button(_player, found.get(), products.get(index)));
        }
        menu.open(_player);
    }

    private MenuButton button(Player _player, Bunker _bunker, Product _product)
    {
        ItemStack item = m_items.create(_product.item(), 1).orElseGet(() -> ItemStack.of(Material.BARRIER));
        int maximum = _product.quantityAt(_bunker.level());
        if (maximum == 0)
        {
            return MenuButton.decoration(MenuIcon.withLines(item, m_messages.text(_player,
                    BunkerMessage.MACHINE_LOCKED, number("level", _product.quantities().firstKey()))));
        }
        Component count = m_messages.text(_player, BunkerMessage.MACHINE_COUNT,
                number("count", m_machines.count(_bunker, _product)), number("maximum", maximum),
                number("days", _product.days()));
        return new MenuButton(MenuIcon.withLines(item, count, m_messages.text(_player, BunkerMessage.MACHINE_TAKE)),
                click ->
                {
                    m_actions.take(click.player(), _product);
                    open(click.player(), _product.machine());
                });
    }

    private static BunkerMessage titleOf(Machine _machine)
    {
        return switch (_machine)
        {
            case KITCHEN -> BunkerMessage.MACHINE_KITCHEN;
            case WORKSHOP -> BunkerMessage.MACHINE_WORKSHOP;
            case LABORATORY -> BunkerMessage.MACHINE_LABORATORY;
        };
    }
}
