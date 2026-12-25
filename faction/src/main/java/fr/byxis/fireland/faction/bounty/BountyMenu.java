package fr.byxis.fireland.faction.bounty;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuBackground;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuCard;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.faction.FactionTexts;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The menus of the bounties: the list that everyone can read, and the choice of a player and of an amount.
 */
public class BountyMenu
{
    private static final int SMALL_ROWS = 4;
    private static final int LARGE_ROWS = 6;
    private static final int ADD_SLOT = 12;
    private static final int LIST_SLOT = 14;
    private static final int PAGE_SIZE = 45;
    private static final int EMPTY_SLOT = 22;
    private static final int TARGET_SLOT = 13;
    private static final int CONFIRM_SLOT = 22;
    private static final int LIST_SIZE = 10;
    private static final int POSTERS_PER_ROW = 5;
    private static final int POSTER_COLUMNS = 2;
    private static final int POSTER_ROWS = 2;
    private static final int POSTER_WIDTH = 36;
    private static final int FIRST_POSTER = 9;
    private static final int FIRST_AMOUNT_X = 16;
    private static final int FIRST_AMOUNT_Y = 59;
    private static final int OFFER_CENTER_X = 34;
    private static final int OFFER_Y = 60;
    private static final TextColor AMOUNT_COLOR = TextColor.color(0x3B2A1C);
    private static final MenuCard ADD_CARD = new MenuCard(0, 4, 3);
    private static final MenuCard LIST_CARD = new MenuCard(5, 4, 3);
    private static final MenuCard TARGET_CARD = new MenuCard(0, 3, 3, 10, true);
    private static final MenuCard CONFIRM_CARD = new MenuCard(21, 6, 1);
    private static final List<Step> STEPS = List.of(
            new Step(10, new MenuCard(16, 2, 1), -1000, Material.RAW_GOLD),
            new Step(11, new MenuCard(14, 2, 1), -100, Material.GOLD_INGOT),
            new Step(12, new MenuCard(12, 2, 1), -10, Material.GOLD_NUGGET),
            new Step(14, new MenuCard(3, 2, 1), 10, Material.GOLD_NUGGET),
            new Step(15, new MenuCard(5, 2, 1), 100, Material.GOLD_INGOT),
            new Step(16, new MenuCard(7, 2, 1), 1000, Material.RAW_GOLD));

    private final Bounties m_bounties;
    private final Wallet m_wallet;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final MenuPages m_bountyPages;
    private final MenuPages m_playerPages;

    /**
     * Create the menus.
     *
     * @param _bounties the bounties
     * @param _wallet   the pocket money
     * @param _texts    the texts
     */
    BountyMenu(Bounties _bounties, Wallet _wallet, FactionTexts _texts)
    {
        this.m_bounties = _bounties;
        this.m_wallet = _wallet;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_layout = new MenuLayout(m_messages);
        this.m_bountyPages = new MenuPages(m_messages, LIST_SIZE);
        this.m_playerPages = new MenuPages(m_messages, PAGE_SIZE);
    }

    /**
     * Show the first menu.
     *
     * @param _player the reader
     * @param _back   opens the previous menu
     */
    public void open(Player _player, Consumer<MenuClick> _back)
    {
        Menu menu = create(_player, SMALL_ROWS, _back, drawing(_player, "bounties", List.of()));
        Consumer<MenuClick> reopen = click -> open(click.player(), _back);
        menu.set(ADD_SLOT, ADD_CARD, new MenuButton(MenuIcon.of(Material.PLAYER_HEAD,
                m_messages.text(_player, BountyMessage.MENU_ADD)), click -> openPlayers(click.player(), 0, reopen)));
        menu.set(LIST_SLOT, LIST_CARD, new MenuButton(MenuIcon.of(Material.CHEST,
                m_messages.text(_player, BountyMessage.MENU_LIST)), click -> openList(click.player(), 0, reopen)));
        menu.open(_player);
    }

    private void openList(Player _player, int _page, Consumer<MenuClick> _back)
    {
        List<Bounty> all = m_bounties.all();
        List<Bounty> shown = m_bountyPages.shown(all, _page);
        Menu menu = create(_player, LARGE_ROWS, _back, drawing(_player, "bounty_list", amounts(shown)));
        for (int slot = 0; slot < shown.size(); slot++)
        {
            Bounty bounty = shown.get(slot);
            int head = FIRST_POSTER + slot % POSTERS_PER_ROW * POSTER_COLUMNS
                    + slot / POSTERS_PER_ROW * POSTER_ROWS * Menu.ROW_SIZE;
            menu.set(slot, new MenuCard(head, 1, POSTER_ROWS, head, true), MenuButton.decoration(MenuIcon.head(
                    bounty.target(), m_messages.text(_player, BountyMessage.MENU_PLAYER, m_texts.player(bounty.target())),
                    m_messages.text(_player, BountyMessage.MENU_AMOUNT, number("money", bounty.amount())),
                    m_messages.text(_player, BountyMessage.MENU_END, FactionTexts.moment(m_bounties.endOf(bounty))))));
        }
        showIfEmpty(menu, _player, all);
        m_bountyPages.addArrows(menu, _player, _page, m_bountyPages.hasNext(all.size(), _page),
                (reader, page) -> openList(reader, page, _back));
        menu.open(_player);
    }

    private static List<MenuText> amounts(List<Bounty> _bounties)
    {
        return IntStream.range(0, _bounties.size()).mapToObj(index -> MenuText.centered(MenuFont.DIGITS,
                FIRST_AMOUNT_X + index % POSTERS_PER_ROW * POSTER_WIDTH,
                FIRST_AMOUNT_Y + index / POSTERS_PER_ROW * POSTER_WIDTH,
                _bounties.get(index).amount() + "$", AMOUNT_COLOR)).toList();
    }

    private void openPlayers(Player _player, int _page, Consumer<MenuClick> _back)
    {
        Consumer<MenuClick> reopen = click -> openPlayers(click.player(), _page, _back);
        List<MenuButton> players = Bukkit.getOnlinePlayers().stream().filter(_player::canSee)
                .filter(target -> m_bounties.refuse(_player, target.getUniqueId()).isEmpty())
                .sorted(Comparator.comparing(Player::getName, String.CASE_INSENSITIVE_ORDER))
                .map(target -> new MenuButton(MenuIcon.head(target.getUniqueId(), m_messages.text(_player,
                        BountyMessage.MENU_PLAYER, m_texts.player(target.getUniqueId()))),
                        click -> openAmount(click.player(), target, 0, reopen))).toList();
        Menu menu = create(_player, LARGE_ROWS, _back, drawing(_player, "people", List.of()));
        List<MenuButton> shown = m_playerPages.shown(players, _page);
        for (int slot = 0; slot < shown.size(); slot++)
        {
            menu.set(slot, shown.get(slot));
        }
        showIfEmpty(menu, _player, players);
        m_playerPages.addArrows(menu, _player, _page, m_playerPages.hasNext(players.size(), _page),
                (reader, page) -> openPlayers(reader, page, _back));
        menu.open(_player);
    }

    private void showIfEmpty(Menu _menu, Player _player, List<?> _all)
    {
        if (_all.isEmpty())
        {
            _menu.set(EMPTY_SLOT, MenuButton.decoration(MenuIcon.of(Material.BARRIER,
                    m_messages.text(_player, BountyMessage.MENU_EMPTY))));
        }
    }

    private void openAmount(Player _player, Player _target, int _amount, Consumer<MenuClick> _back)
    {
        UUID target = _target.getUniqueId();
        Menu menu = create(_player, SMALL_ROWS, _back, drawing(_player, _amount > 0 ? "bounty_offer" : "bounty_amount",
                List.of(MenuText.centered(MenuFont.TEXT, OFFER_CENTER_X, OFFER_Y, _amount + "$", AMOUNT_COLOR))));
        menu.set(TARGET_SLOT, TARGET_CARD, MenuButton.decoration(MenuIcon.head(target,
                m_messages.text(_player, BountyMessage.MENU_PLAYER, m_texts.player(target)),
                m_messages.text(_player, BountyMessage.MENU_AMOUNT, number("money", _amount)))));
        int most = m_wallet.balance(_player).min(BigDecimal.valueOf(Integer.MAX_VALUE))
                .setScale(0, RoundingMode.DOWN).intValueExact();
        for (Step step : STEPS)
        {
            BountyMessage name = step.money() > 0 ? BountyMessage.MENU_MORE : BountyMessage.MENU_LESS;
            menu.set(step.slot(), step.card(), new MenuButton(MenuIcon.of(step.icon(),
                    m_messages.text(_player, name, number("money", Math.abs(step.money())))),
                    click -> openAmount(click.player(), _target, Math.clamp((long) _amount + step.money(), 0,
                            Math.max(most, 0)), _back)));
        }
        if (_amount > 0)
        {
            menu.set(CONFIRM_SLOT, CONFIRM_CARD, new MenuButton(MenuIcon.of(Material.LIME_DYE,
                    m_messages.text(_player, BountyMessage.MENU_CONFIRM, number("money", _amount))),
                    click -> offer(click.player(), _target, _amount)));
        }
        menu.open(_player);
    }

    private void offer(Player _player, Player _target, int _amount)
    {
        _player.closeInventory();
        Optional<MessageKey> refusal = m_bounties.offer(_player, _target, _amount);
        if (refusal.isPresent())
        {
            m_messages.error(_player, refusal.get());
            return;
        }
        m_messages.success(_player, BountyMessage.OFFER_DONE, number("money", _amount),
                m_texts.player(_target.getUniqueId()));
        m_messages.error(_target, BountyMessage.OFFER_RECEIVED, number("money", _amount));
    }

    private Menu create(Player _player, int _rows, Consumer<MenuClick> _back, MenuBackground _background)
    {
        Menu menu = new Menu(m_messages.text(_player, BountyMessage.MENU_TITLE), _rows, _background);
        m_layout.apply(menu, _player, _back);
        return menu;
    }

    private MenuDrawing drawing(Player _player, String _name, List<MenuText> _texts)
    {
        return new MenuDrawing(_name, m_messages.languageOf(_player), _texts);
    }

    private record Step(int slot, MenuCard card, int money, Material icon)
    {
    }
}
