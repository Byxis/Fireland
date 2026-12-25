package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.hub.moderation.StaffFactType;
import fr.byxis.fireland.hub.moderation.StaffTrace;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The sheets of the players: their inventory and their state, read again while the sheet is open. The items move like in
 * a chest, see {@link SheetItems}.
 */
public class PlayerSheets
{
    /** How often {@link #run} is called. */
    public static final long PERIOD_TICKS = 10;

    private static final int ROWS = 6;
    private static final int BUILDING_SLOT = 13;
    private static final int STATE_SLOT = 46;
    private static final int COMBAT_SLOT = 47;
    private static final int MONEY_SLOT = 48;
    private static final int BANK_SLOT = 49;
    private static final int BACKPACK_SLOT = 50;
    private static final int GO_SLOT = 52;
    private static final String DRAWING = "staff_sheet";
    private static final String UNREADABLE_DRAWING = "staff_unreadable";
    private static final MenuModel STATE_MODEL = new MenuModel("staff_state");
    private static final MenuModel AWAY_MODEL = new MenuModel("staff_away");
    private static final MenuModel CALM_MODEL = new MenuModel("staff_calm");
    private static final MenuModel FIGHT_MODEL = new MenuModel("staff_fight");
    private static final MenuModel MONEY_MODEL = new MenuModel("staff_money");
    private static final MenuModel BANK_MODEL = new MenuModel("staff_bank");
    private static final MenuModel BACKPACK_MODEL = new MenuModel("staff_backpack");
    private static final MenuModel GO_MODEL = new MenuModel("staff_go");

    private final Function<Player, PlayerState> m_reader;
    private final Predicate<Player> m_isBuilding;
    private final AwayInventory m_away;
    private final AwayChanges m_changes;
    private final SheetText m_text;
    private final BiConsumer<Player, Player> m_watch;
    private final BackpackDesk m_backpacks;
    private final StaffTrace m_trace;
    private final MenuLayout m_layout;
    private final Map<UUID, Sheet> m_open = new HashMap<>();
    private int m_arrivals;

    /**
     * Create the sheets.
     *
     * @param _reader     reads the state of a connected player
     * @param _isBuilding tells if a connected player is in the build mode, with items that are not from the game
     * @param _away       reads the inventory of a player who is away
     * @param _changes    keeps the changes for a player who is away
     * @param _text       writes the icons
     * @param _watch      brings a moderator to a player
     * @param _backpacks  shows and closes the backpacks
     * @param _trace      records what the staff reads and moves
     */
    public PlayerSheets(Function<Player, PlayerState> _reader, Predicate<Player> _isBuilding, AwayInventory _away,
                        AwayChanges _changes, SheetText _text, BiConsumer<Player, Player> _watch, BackpackDesk _backpacks, StaffTrace _trace)
    {
        this.m_reader = _reader;
        this.m_isBuilding = _isBuilding;
        this.m_away = _away;
        this.m_changes = _changes;
        this.m_text = _text;
        this.m_watch = _watch;
        this.m_backpacks = _backpacks;
        this.m_trace = _trace;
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
        Player target = Bukkit.getPlayer(_target.uuid());
        if (_moderator.getUniqueId().equals(_target.uuid()))
        {
            m_text.messages().error(_moderator, SheetMessage.SELF);
        }
        else if (target != null)
        {
            openConnected(_moderator, _target, target, _back);
        }
        else
        {
            int arrivals = m_arrivals;
            Consumer<Optional<AwayPlayer>> answer = content ->
            {
                if (_moderator.isOnline() && arrivals == m_arrivals)
                {
                    openAway(_moderator, _target, content, _back);
                }
                else if (_moderator.isOnline())
                {
                    open(_moderator, _target, _back);
                }
            };
            m_away.read(_target.uuid(), found -> answer.accept(Optional.of(found)), failure ->
            {
                m_text.messages().error(_moderator, failure);
                answer.accept(Optional.empty());
            });
        }
    }

    private void openAway(Player _moderator, KnownPlayer _target, Optional<AwayPlayer> _content, Consumer<MenuClick> _back)
    {
        m_trace.read(_moderator, _target.name());
        Menu menu = create(_moderator, _target, SheetMessage.TITLE_AWAY, _content.isPresent() ? DRAWING : UNREADABLE_DRAWING, _back);
        menu.set(BANK_SLOT, bankButton(_moderator, _target));
        menu.set(MONEY_SLOT, new MenuButton(m_text.icon(Material.GOLD_INGOT, _moderator, SheetMessage.MONEY,
                SheetMessage.MONEY_AWAY), click -> type(click.player(), "balance " + _target.name()), MONEY_MODEL));
        Optional<Belongings> items = _content.filter(found -> !found.isBuilding())
                .map(found -> new AwayItems(_target.uuid(), found, m_changes));
        _content.ifPresent(found -> menu.set(STATE_SLOT, MenuButton.decoration(m_text.away(_moderator, found), AWAY_MODEL)));
        boolean isBuilding = _content.filter(AwayPlayer::isBuilding).isPresent();
        addItemButtons(menu, _moderator, items, isBuilding);
        show(_moderator, new Sheet(menu, _target, false, isBuilding, items));
    }

    private void openConnected(Player _moderator, KnownPlayer _target, Player _player, Consumer<MenuClick> _back)
    {
        m_trace.read(_moderator, _target.name());
        Menu menu = create(_moderator, _target, SheetMessage.TITLE, DRAWING, _back);
        boolean isBuilding = m_isBuilding.test(_player);
        Optional<Belongings> items = isBuilding ? Optional.empty() : Optional.of(new CarriedItems(_player));
        menu.set(BANK_SLOT, bankButton(_moderator, _target));
        menu.set(GO_SLOT, new MenuButton(m_text.icon(Material.ENDER_PEARL, _moderator, SheetMessage.GO), click ->
        {
            click.player().closeInventory();
            Optional.ofNullable(Bukkit.getPlayer(_target.uuid())).ifPresent(found -> m_watch.accept(click.player(), found));
        }, GO_MODEL));
        addItemButtons(menu, _moderator, items, isBuilding);
        show(_moderator, new Sheet(menu, _target, true, isBuilding, items));
    }

    private void addItemButtons(Menu _menu, Player _moderator, Optional<Belongings> _items, boolean _isBuilding)
    {
        _items.ifPresent(items -> _menu.set(BACKPACK_SLOT, new MenuButton(
                m_text.icon(Material.LEATHER, _moderator, SheetMessage.BACKPACK),
                click -> m_backpacks.inspect(click.player(), IntStream.range(0, SheetLayout.INVENTORY_SIZE)
                        .mapToObj(items::at).toList()), BACKPACK_MODEL)));
        if (_isBuilding)
        {
            _menu.set(BUILDING_SLOT, MenuButton.decoration(m_text.icon(Material.BRICKS, _moderator, SheetMessage.BUILDING)));
        }
    }

    private Menu create(Player _moderator, KnownPlayer _target, SheetMessage _title, String _drawing,
                        Consumer<MenuClick> _back)
    {
        Menu menu = new Menu(m_text.text(_moderator, _title, SheetText.name(_target)), ROWS,
                new MenuDrawing(_drawing, m_text.messages().languageOf(_moderator), List.of()));
        m_layout.apply(menu, _moderator, _back);
        return menu;
    }

    private MenuButton bankButton(Player _moderator, KnownPlayer _target)
    {
        return new MenuButton(m_text.icon(Material.CHEST, _moderator, SheetMessage.BANK),
                click -> type(click.player(), "bank see " + _target.name()), BANK_MODEL);
    }

    private void show(Player _moderator, Sheet _sheet)
    {
        _sheet.items().ifPresent(items -> _sheet.menu().setItems(new SheetItems(_moderator, items, deskOf(_moderator, _sheet))));
        update(_moderator, _sheet);
        _sheet.menu().open(_moderator);
        m_open.put(_moderator.getUniqueId(), _sheet);
    }

    private ItemDesk deskOf(Player _moderator, Sheet _sheet)
    {
        return new ItemDesk()
        {
            @Override
            public Optional<SheetMessage> refusal()
            {
                Player target = Bukkit.getPlayer(_sheet.target().uuid());
                if (!isCurrent(_sheet))
                {
                    return Optional.of(changeOf(_sheet));
                }
                return target != null && target.isDead() ? Optional.of(SheetMessage.PLAYER_DEAD) : Optional.empty();
            }

            @Override
            public void release(ItemStack _item)
            {
                Optional.ofNullable(Bukkit.getPlayer(_sheet.target().uuid()))
                        .ifPresent(target -> m_backpacks.close(target, _item));
            }

            @Override
            public void refuse(SheetMessage _reason)
            {
                m_text.messages().error(_moderator, _reason);
            }

            @Override
            public void record(ItemStack _item, int _amount)
            {
                m_trace.move(_amount > 0 ? StaffFactType.STAFF_GAVE : StaffFactType.STAFF_TOOK, _moderator,
                        _sheet.target().name(), _item, Math.abs(_amount));
            }

            @Override
            public void refresh()
            {
                update(_moderator, _sheet);
            }
        };
    }

    /**
     * Put away what the moderators have on their cursor. Call it when the plugin stops, while the sheets still work.
     */
    public void clearCursors()
    {
        m_open.values().forEach(sheet -> sheet.menu().clearCursor());
    }

    /**
     * Close the sheets that show what a player had before their connection.
     *
     * @param _player the identifier of the player who connects
     */
    void arrive(UUID _player)
    {
        m_arrivals++;
        for (Map.Entry<UUID, Sheet> open : List.copyOf(m_open.entrySet()))
        {
            Player moderator = Bukkit.getPlayer(open.getKey());
            if (moderator != null && open.getValue().target().uuid().equals(_player) && isReading(moderator, open.getValue()))
            {
                close(moderator, SheetMessage.PLAYER_BACK);
            }
        }
    }

    private static boolean isReading(Player _moderator, Sheet _sheet)
    {
        return _sheet.menu().getInventory().getViewers().contains(_moderator);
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
            if (moderator == null || !isReading(moderator, sheet))
            {
                m_open.remove(open.getKey());
            }
            else if (isCurrent(sheet))
            {
                update(moderator, sheet);
            }
            else
            {
                close(moderator, changeOf(sheet));
            }
        }
    }

    private void close(Player _moderator, SheetMessage _reason)
    {
        m_open.remove(_moderator.getUniqueId());
        _moderator.closeInventory();
        m_text.messages().error(_moderator, _reason);
    }

    private void update(Player _moderator, Sheet _sheet)
    {
        _sheet.items().ifPresent(items -> showItems(_moderator, _sheet.menu(), items));
        Player target = Bukkit.getPlayer(_sheet.target().uuid());
        if (target != null)
        {
            PlayerState state = m_reader.apply(target);
            _sheet.menu().set(STATE_SLOT, MenuButton.decoration(m_text.body(_moderator, state.body()), STATE_MODEL));
            _sheet.menu().set(COMBAT_SLOT, MenuButton.decoration(m_text.fight(_moderator, state.fight()),
                    state.fight().isFighting() ? FIGHT_MODEL : CALM_MODEL));
            _sheet.menu().set(MONEY_SLOT, MenuButton.decoration(m_text.fortune(_moderator, state.fortune()), MONEY_MODEL));
        }
    }

    private void showItems(Player _moderator, Menu _menu, Belongings _items)
    {
        for (int slot = 0; slot < SheetLayout.INVENTORY_SIZE; slot++)
        {
            int place = SheetLayout.inventorySlot(slot).orElseThrow();
            _menu.set(slot, MenuButton.decoration(_items.isReadable(place) ? _items.at(place)
                    : MenuIcon.of(Material.BARRIER, m_text.text(_moderator, SheetMessage.UNREADABLE))));
        }
    }

    private static void type(Player _moderator, String _command)
    {
        _moderator.closeInventory();
        _moderator.performCommand(_command);
    }

    private boolean isCurrent(Sheet _sheet)
    {
        Player target = Bukkit.getPlayer(_sheet.target().uuid());
        return target == null ? !_sheet.isConnected()
                : _sheet.isConnected() && _sheet.isBuilding() == m_isBuilding.test(target);
    }

    private static SheetMessage changeOf(Sheet _sheet)
    {
        if (!_sheet.isConnected())
        {
            return SheetMessage.PLAYER_BACK;
        }
        return Bukkit.getPlayer(_sheet.target().uuid()) == null ? SheetMessage.PLAYER_LEFT : SheetMessage.BUILDING_CHANGED;
    }

    private record Sheet(Menu menu, KnownPlayer target, boolean isConnected, boolean isBuilding, Optional<Belongings> items)
    {
    }
}
