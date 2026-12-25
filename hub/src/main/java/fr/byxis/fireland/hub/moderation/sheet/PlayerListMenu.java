package fr.byxis.fireland.hub.moderation.sheet;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.menu.MenuTile;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.Comparator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The list of the connected players, those in combat first and in red on the drawn menu. A left click goes to a player, a right
 * click opens their sheet.
 */
public class PlayerListMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = 45;
    private static final int EMPTY_SLOT = 22;
    private static final int PREVIOUS_SLOT = 48;
    private static final int LEAVE_SLOT = 49;
    private static final int NEXT_SLOT = 50;
    private static final MenuModel LEAVE_MODEL = new MenuModel("staff_leave");

    private final Function<Player, PlayerState> m_reader;
    private final Predicate<Player> m_isFighting;
    private final PlayerSheets m_sheets;
    private final SheetText m_text;
    private final BiConsumer<Player, Player> m_watch;
    private final Consumer<Player> m_leave;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _reader     reads the state of a player
     * @param _isFighting tells if a player is in combat
     * @param _sheets     the sheets of the players
     * @param _text       writes the icons
     * @param _watch      brings a moderator to a player
     * @param _leave      ends the staff mode of a moderator
     */
    public PlayerListMenu(Function<Player, PlayerState> _reader, Predicate<Player> _isFighting, PlayerSheets _sheets,
                          SheetText _text, BiConsumer<Player, Player> _watch, Consumer<Player> _leave)
    {
        this.m_reader = _reader;
        this.m_isFighting = _isFighting;
        this.m_sheets = _sheets;
        this.m_text = _text;
        this.m_watch = _watch;
        this.m_leave = _leave;
        this.m_layout = new MenuLayout(_text.messages());
    }

    /**
     * Show the first page.
     *
     * @param _moderator the reader
     */
    public void open(Player _moderator)
    {
        open(_moderator, 0);
    }

    /**
     * Show the sheet of a player, with a button that goes back to the list.
     *
     * @param _moderator the reader
     * @param _target    the player, connected or not
     */
    public void openSheet(Player _moderator, KnownPlayer _target)
    {
        m_sheets.open(_moderator, _target, click -> open(click.player()));
    }

    private void open(Player _moderator, int _page)
    {
        List<? extends Player> players = Bukkit.getOnlinePlayers().stream().filter(player -> !player.equals(_moderator))
                .sorted(Comparator.comparing((Player player) -> !m_isFighting.test(player))
                        .thenComparing(Player::getName, String.CASE_INSENSITIVE_ORDER)).toList();
        List<? extends Player> shown = players.stream().skip((long) _page * PAGE_SIZE).limit(PAGE_SIZE).toList();
        Menu menu = new Menu(m_text.text(_moderator, SheetMessage.LIST_TITLE), ROWS,
                new MenuDrawing("staff_list", m_text.messages().languageOf(_moderator), alerts(shown)));
        m_layout.apply(menu, _moderator);
        for (int slot = 0; slot < shown.size(); slot++)
        {
            menu.set(slot, head(_moderator, shown.get(slot), _page));
        }
        if (shown.isEmpty())
        {
            menu.set(EMPTY_SLOT, MenuButton.decoration(
                    MenuIcon.of(Material.BARRIER, m_text.text(_moderator, SheetMessage.LIST_EMPTY))));
        }
        menu.set(LEAVE_SLOT, new MenuButton(
                MenuIcon.of(Material.OAK_DOOR, m_text.text(_moderator, SheetMessage.LIST_LEAVE)),
                click -> m_leave.accept(click.player()), LEAVE_MODEL));
        if (_page > 0)
        {
            menu.set(PREVIOUS_SLOT, pageButton(_moderator, EconomyMessage.PREVIOUS_PAGE, _page - 1));
        }
        if (players.size() > (_page + 1) * PAGE_SIZE)
        {
            menu.set(NEXT_SLOT, pageButton(_moderator, EconomyMessage.NEXT_PAGE, _page + 1));
        }
        menu.open(_moderator);
    }

    private List<MenuText> alerts(List<? extends Player> _shown)
    {
        return IntStream.range(0, _shown.size()).filter(slot -> m_isFighting.test(_shown.get(slot)))
                .mapToObj(MenuTile.ALERT::at).toList();
    }

    private MenuButton pageButton(Player _moderator, MessageKey _name, int _page)
    {
        return new MenuButton(MenuIcon.of(Material.ARROW, m_text.text(_moderator, _name)),
                click -> open(click.player(), _page),
                _name == EconomyMessage.NEXT_PAGE ? MenuModel.NEXT_PAGE : MenuModel.PREVIOUS_PAGE);
    }

    private MenuButton head(Player _moderator, Player _target, int _page)
    {
        KnownPlayer target = new KnownPlayer(_target.getUniqueId(), _target.getName());
        return new MenuButton(m_text.head(_moderator, target, m_reader.apply(_target)),
                click -> click(click, target, _page));
    }

    private void click(MenuClick _click, KnownPlayer _target, int _page)
    {
        Player moderator = _click.player();
        Player target = Bukkit.getPlayer(_target.uuid());
        if (_click.type().isRightClick() || target == null)
        {
            m_sheets.open(moderator, _target, back -> open(back.player(), _page));
        }
        else
        {
            moderator.closeInventory();
            m_watch.accept(moderator, target);
        }
    }
}
