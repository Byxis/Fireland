package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.player.KnownPlayer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The sheets of the players: their inventory and their state, read again while the sheet is open. The items are copies.
 */
public class PlayerSheets
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 10;

    private static final int ROWS = 6;
    private static final int STATE_SLOT = 46;
    private static final int COMBAT_SLOT = 47;
    private static final int MONEY_SLOT = 48;
    private static final int BANK_SLOT = 49;
    private static final int BACKPACK_SLOT = 50;
    private static final int GO_SLOT = 52;

    private final Function<Player, PlayerState> m_reader;
    private final AwayInventory m_away;
    private final SheetText m_text;
    private final BiConsumer<Player, Player> m_watch;
    private final BiConsumer<Player, Collection<ItemStack>> m_backpack;
    private final MenuLayout m_layout;
    private final Map<UUID, Sheet> m_open = new HashMap<>();

    /**
     * Create the sheets.
     *
     * @param _reader   reads the state of a connected player
     * @param _away     reads the inventory of a player who is away
     * @param _text     writes the icons
     * @param _watch    brings a moderator to a player
     * @param _backpack shows to a moderator the backpack among some items
     */
    public PlayerSheets(Function<Player, PlayerState> _reader, AwayInventory _away, SheetText _text,
                        BiConsumer<Player, Player> _watch, BiConsumer<Player, Collection<ItemStack>> _backpack)
    {
        this.m_reader = _reader;
        this.m_away = _away;
        this.m_text = _text;
        this.m_watch = _watch;
        this.m_backpack = _backpack;
        this.m_layout = new MenuLayout(_text.messages());
    }

    /**
     * Show a player to a moderator. The sheet of a player who is away opens a moment later, once their file is read.
     *
     * @param _moderator the moderator
     * @param _target    the player, connected or not
     * @param _back      opens the previous menu
     */
    void open(Player _moderator, KnownPlayer _target, Consumer<MenuClick> _back)
    {
        if (_moderator.getUniqueId().equals(_target.uuid()))
        {
            m_text.messages().error(_moderator, SheetMessage.SELF);
        }
        else if (Bukkit.getPlayer(_target.uuid()) == null)
        {
            m_away.read(_target.uuid(), found -> openAway(_moderator, _target, Optional.of(found), _back), failure ->
            {
                m_text.messages().error(_moderator, failure);
                openAway(_moderator, _target, Optional.empty(), _back);
            });
        }
        else
        {
            openConnected(_moderator, _target, _back);
        }
    }

    private void openAway(Player _moderator, KnownPlayer _target, Optional<AwayPlayer> _content, Consumer<MenuClick> _back)
    {
        if (!_moderator.isOnline())
        {
            return;
        }
        if (Bukkit.getPlayer(_target.uuid()) != null)
        {
            openConnected(_moderator, _target, _back);
            return;
        }
        Menu menu = create(_moderator, _target, SheetMessage.TITLE_AWAY, _back);
        List<ItemStack> items = _content.map(AwayPlayer::items).orElseGet(List::of);
        _content.ifPresent(found ->
        {
            showItems(menu, items);
            found.unreadable().forEach(slot -> showUnreadable(menu, _moderator, slot));
            menu.set(STATE_SLOT, MenuButton.decoration(m_text.away(_moderator, found)));
        });
        menu.set(MONEY_SLOT, new MenuButton(m_text.icon(Material.GOLD_INGOT, _moderator, SheetMessage.MONEY,
                List.of(m_text.text(_moderator, SheetMessage.MONEY_AWAY))),
                click -> type(click.player(), "balance " + _target.name())));
        menu.set(BACKPACK_SLOT, new MenuButton(button(_moderator, Material.LEATHER, SheetMessage.BACKPACK),
                click -> m_backpack.accept(click.player(), items)));
        show(_moderator, new Sheet(menu, _target, false));
    }

    private void openConnected(Player _moderator, KnownPlayer _target, Consumer<MenuClick> _back)
    {
        Menu menu = create(_moderator, _target, SheetMessage.TITLE, _back);
        menu.set(BACKPACK_SLOT, new MenuButton(button(_moderator, Material.LEATHER, SheetMessage.BACKPACK),
                click -> withPlayer(_target, player -> m_backpack.accept(click.player(), itemsOf(player)))));
        menu.set(GO_SLOT, new MenuButton(button(_moderator, Material.ENDER_PEARL, SheetMessage.GO), click ->
        {
            click.player().closeInventory();
            withPlayer(_target, player -> m_watch.accept(click.player(), player));
        }));
        withPlayer(_target, player -> update(menu, _moderator, player));
        show(_moderator, new Sheet(menu, _target, true));
    }

    private Menu create(Player _moderator, KnownPlayer _target, SheetMessage _title, Consumer<MenuClick> _back)
    {
        Menu menu = new Menu(m_text.text(_moderator, _title, SheetText.name(_target)), ROWS);
        m_layout.apply(menu, _moderator, _back);
        menu.set(BANK_SLOT, new MenuButton(button(_moderator, Material.CHEST, SheetMessage.BANK),
                click -> type(click.player(), "bank see " + _target.name())));
        return menu;
    }

    private void show(Player _moderator, Sheet _sheet)
    {
        _sheet.menu().open(_moderator);
        m_open.put(_moderator.getUniqueId(), _sheet);
    }

    /**
     * Read the open sheets again, and close those of the players who connected or disconnected in between.
     */
    public void run()
    {
        for (Map.Entry<UUID, Sheet> open : List.copyOf(m_open.entrySet()))
        {
            Player moderator = Bukkit.getPlayer(open.getKey());
            Sheet sheet = open.getValue();
            if (moderator == null || !sheet.menu().getInventory().getViewers().contains(moderator))
            {
                m_open.remove(open.getKey());
                continue;
            }
            Player target = Bukkit.getPlayer(sheet.target().uuid());
            if (sheet.isConnected() != (target != null))
            {
                m_open.remove(open.getKey());
                moderator.closeInventory();
                m_text.messages().error(moderator, target == null ? SheetMessage.PLAYER_LEFT : SheetMessage.PLAYER_BACK);
            }
            else if (target != null)
            {
                update(sheet.menu(), moderator, target);
            }
        }
    }

    private void update(Menu _menu, Player _moderator, Player _target)
    {
        PlayerState state = m_reader.apply(_target);
        showItems(_menu, itemsOf(_target));
        _menu.set(STATE_SLOT, MenuButton.decoration(m_text.body(_moderator, state.body())));
        _menu.set(COMBAT_SLOT, MenuButton.decoration(m_text.fight(_moderator, state.fight())));
        _menu.set(MONEY_SLOT, MenuButton.decoration(m_text.fortune(_moderator, state.fortune())));
    }

    private static void showItems(Menu _menu, List<ItemStack> _items)
    {
        for (int slot = 0; slot < SheetLayout.INVENTORY_SIZE; slot++)
        {
            _menu.set(slot, MenuButton.decoration(_items.get(SheetLayout.inventorySlot(slot).orElseThrow())));
        }
    }

    private void showUnreadable(Menu _menu, Player _moderator, int _inventorySlot)
    {
        for (int slot = 0; slot < SheetLayout.INVENTORY_SIZE; slot++)
        {
            if (SheetLayout.inventorySlot(slot).orElseThrow() == _inventorySlot)
            {
                _menu.set(slot, MenuButton.decoration(button(_moderator, Material.BARRIER, SheetMessage.UNREADABLE)));
            }
        }
    }

    private static List<ItemStack> itemsOf(Player _player)
    {
        List<ItemStack> items = new ArrayList<>();
        for (int slot = 0; slot < SheetLayout.INVENTORY_SIZE; slot++)
        {
            items.add(Objects.requireNonNullElseGet(_player.getInventory().getItem(slot), ItemStack::empty).clone());
        }
        return items;
    }

    private static void withPlayer(KnownPlayer _target, Consumer<Player> _action)
    {
        Optional.ofNullable(Bukkit.getPlayer(_target.uuid())).ifPresent(_action);
    }

    private static void type(Player _moderator, String _command)
    {
        _moderator.closeInventory();
        _moderator.performCommand(_command);
    }

    private ItemStack button(Player _moderator, Material _material, SheetMessage _name)
    {
        return MenuIcon.of(_material, m_text.text(_moderator, _name));
    }

    private record Sheet(Menu menu, KnownPlayer target, boolean isConnected)
    {
    }
}
