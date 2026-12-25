package fr.byxis.fireland.economy.booster;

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
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuPanel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.economy.token.Tokens;
import java.time.Duration;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * The menus of the boosters. Everyone can see the active booster and the line. The ones who come from the intendant can
 * also buy a booster.
 */
public class BoosterMenu
{
    private static final int LINE_ROWS = 2;
    private static final int SHOP_ROWS = 6;
    private static final int ACTIVE_SLOT = 0;
    private static final int TOKENS_SLOT = 8;
    private static final int SHOWN_IN_LINE = TOKENS_SLOT - ACTIVE_SLOT - 1;
    private static final int FIRST_LEVEL_SLOT = 11;
    private static final List<Integer> HOURS = List.of(1, 3, 5);
    private static final int CARD_COLUMNS = 3;
    private static final int FIRST_PRICE_X = 37;
    private static final int FIRST_PRICE_Y = 58;
    private static final int SLOT_WIDTH = 18;
    private static final TextColor PRICE_COLOR = TextColor.color(0x1F6A78);
    private static final MenuModel WAITING = new MenuModel("booster_waiting");

    private final Boosters m_boosters;
    private final TokenCashier m_cashier;
    private final Tokens m_tokens;
    private final PlayerDirectory m_players;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final InstantSource m_clock;

    /**
     * Create the menus.
     *
     * @param _boosters the boosters
     * @param _cashier  takes the payments
     * @param _tokens   gives the balance to show
     * @param _players  gives the name of the buyers
     * @param _messages the texts
     * @param _clock    the current time
     */
    public BoosterMenu(Boosters _boosters, TokenCashier _cashier, Tokens _tokens, PlayerDirectory _players,
            Messages _messages, InstantSource _clock)
    {
        this.m_boosters = _boosters;
        this.m_cashier = _cashier;
        this.m_tokens = _tokens;
        this.m_players = _players;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_clock = _clock;
    }

    /**
     * Show the active booster and the line.
     *
     * @param _player who reads the menu
     */
    public void open(Player _player)
    {
        Menu menu = new TokenMenu(text(_player, EconomyMessage.BOOSTER_TITLE), LINE_ROWS,
                new MenuPanel(LINE_ROWS, List.of()));
        m_layout.apply(menu, _player);
        fillLine(menu, _player, () -> open(_player));
        menu.open(_player);
    }

    /**
     * Show the line and sell boosters.
     *
     * @param _player who reads the menu
     * @param _back   opens the previous menu
     */
    public void openShop(Player _player, Consumer<MenuClick> _back)
    {
        Menu menu = new TokenMenu(text(_player, EconomyMessage.BOOSTER_TITLE), SHOP_ROWS,
                new MenuDrawing("boosters", m_messages.languageOf(_player), prices()));
        m_layout.apply(menu, _player, _back);
        fillLine(menu, _player, () -> openShop(_player, _back));
        for (BoosterLevel level : BoosterLevel.ALL)
        {
            int slot = FIRST_LEVEL_SLOT + 2 * (level.number() - 1);
            int row = 1;
            menu.set(slot, card(level, row), MenuButton.decoration(MenuIcon.of(Material.PAPER,
                    text(_player, EconomyMessage.BOOSTER_LEVEL, number("level", level.number())),
                    text(_player, EconomyMessage.BOOSTER_EXPERIENCE, number("value", level.experiencePercent())),
                    text(_player, EconomyMessage.BOOSTER_MONEY, number("value", level.maximumCreatureMoney())),
                    text(_player, EconomyMessage.BOOSTER_KILLS, number("value", level.killPercent())),
                    text(_player, EconomyMessage.BOOSTER_LOOTS))));
            for (int hours : HOURS)
            {
                slot += Menu.ROW_SIZE;
                row++;
                menu.set(slot, card(level, row), new MenuButton(MenuIcon.of(Material.FIREWORK_ROCKET,
                        text(_player, EconomyMessage.BOOSTER_OFFER, number("level", level.number()),
                                number("hours", hours)),
                        text(_player, EconomyMessage.BOOSTER_PRICE, number("price", level.price(hours)))),
                        click -> buy(click.player(), level, hours, _back)));
            }
        }
        menu.open(_player);
    }

    private static MenuCard card(BoosterLevel _level, int _row)
    {
        return new MenuCard(_row * Menu.ROW_SIZE + (_level.number() - 1) * CARD_COLUMNS, CARD_COLUMNS, 1);
    }

    private static List<MenuText> prices()
    {
        List<MenuText> texts = new ArrayList<>();
        for (BoosterLevel level : BoosterLevel.ALL)
        {
            for (int row = 0; row < HOURS.size(); row++)
            {
                texts.addAll(MenuText.centered(MenuFont.TEXT,
                        FIRST_PRICE_X + (level.number() - 1) * CARD_COLUMNS * SLOT_WIDTH, FIRST_PRICE_Y + row * SLOT_WIDTH,
                        String.valueOf(level.price(HOURS.get(row))), PRICE_COLOR).withToken());
            }
        }
        return texts;
    }

    /**
     * Show the new balance to a player who looks at this menu.
     *
     * @param _player the player
     */
    void refreshTokens(Player _player)
    {
        if (_player.getOpenInventory().getTopInventory().getHolder() instanceof TokenMenu menu)
        {
            showTokens(menu, _player);
        }
    }

    private void fillLine(Menu _menu, Player _player, Runnable _refresh)
    {
        _menu.set(ACTIVE_SLOT, m_boosters.active()
                .map(booster -> MenuButton.decoration(MenuIcon.of(Material.LIME_WOOL,
                        text(_player, EconomyMessage.BOOSTER_ACTIVE, number("level", booster.level().number())),
                        text(_player, EconomyMessage.BOOSTER_BUYER, name(booster)),
                        text(_player, EconomyMessage.BOOSTER_REMAINING, remaining(booster))), new MenuModel("booster_on")))
                .orElseGet(() -> MenuButton.decoration(MenuIcon.of(Material.RED_WOOL,
                        text(_player, EconomyMessage.BOOSTER_NONE)), new MenuModel("booster_off"))));
        List<Booster> waiting = m_boosters.waiting();
        for (int i = 0; i < Math.min(SHOWN_IN_LINE, waiting.size()); i++)
        {
            _menu.set(ACTIVE_SLOT + 1 + i, waitingButton(_player, waiting.get(i), _refresh));
        }
        showTokens(_menu, _player);
    }

    private void showTokens(Menu _menu, Player _player)
    {
        _menu.set(TOKENS_SLOT, MenuButton.decoration(MenuIcon.of(Material.SUNFLOWER,
                m_tokens.balance(_player.getUniqueId())
                        .map(balance -> text(_player, EconomyMessage.TOKENS_BALANCE, number("amount", balance)))
                        .orElseGet(() -> text(_player, EconomyMessage.TOKENS_UNAVAILABLE))), new MenuModel("tokens")));
    }

    private MenuButton waitingButton(Player _player, Booster _booster, Runnable _refresh)
    {
        Component name = text(_player, EconomyMessage.BOOSTER_WAITING, number("level", _booster.level().number()),
                number("hours", _booster.hours()));
        Component buyer = text(_player, EconomyMessage.BOOSTER_BUYER, name(_booster));
        if (!_booster.buyer().equals(_player.getUniqueId()))
        {
            return MenuButton.decoration(MenuIcon.of(Material.CLOCK, name, buyer), WAITING);
        }
        Component cancel = text(_player, EconomyMessage.BOOSTER_CANCEL, number("price", _booster.price()));
        return new MenuButton(MenuIcon.of(Material.CLOCK, name, buyer, cancel), click ->
        {
            if (click.type().isShiftClick())
            {
                cancel(click.player(), _booster);
                _refresh.run();
            }
        }, WAITING);
    }

    private void cancel(Player _player, Booster _booster)
    {
        if (m_boosters.cancel(_player.getUniqueId(), _booster.id()))
        {
            m_messages.success(_player, EconomyMessage.BOOSTER_CANCELLED, number("price", _booster.price()));
        }
        else
        {
            m_messages.error(_player, EconomyMessage.BOOSTER_TOO_LATE);
        }
    }

    private void buy(Player _player, BoosterLevel _level, int _hours, Consumer<MenuClick> _back)
    {
        int price = _level.price(_hours);
        Purchase purchase = Purchase.of(price, Reason.BOOSTER, "Level " + _level.number() + ", " + _hours + " h");
        m_cashier.charge(_player, purchase, invoice ->
                m_boosters.add(_player.getUniqueId(), _level, _hours, new Booster.Payment(price, invoice.number()),
                        booster -> confirm(_player, booster, _back),
                        () -> m_messages.error(_player, EconomyMessage.BOOSTER_REFUNDED)));
    }

    private void confirm(Player _player, Booster _booster, Consumer<MenuClick> _back)
    {
        boolean isWaiting = m_boosters.waiting().stream().anyMatch(booster -> booster.id() == _booster.id());
        m_messages.success(_player, isWaiting ? EconomyMessage.BOOSTER_QUEUED : EconomyMessage.BOOSTER_BOUGHT);
        if (_player.isOnline() && _player.getOpenInventory().getTopInventory().getHolder() instanceof Menu)
        {
            openShop(_player, _back);
        }
    }

    private TagResolver remaining(Booster _booster)
    {
        Duration remaining = Duration.between(m_clock.instant(), _booster.endsAt());
        return TagResolver.resolver(
                number("hours", Math.max(0, remaining.toHours())),
                number("minutes", Math.max(0, remaining.toMinutesPart())));
    }

    private TagResolver name(Booster _booster)
    {
        return Placeholder.unparsed("player",
                m_players.find(_booster.buyer()).map(KnownPlayer::name).orElse("?"));
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }

    /**
     * A menu that shows the tokens of the player, which may change while it is open.
     */
    private static final class TokenMenu extends Menu
    {
        private TokenMenu(Component _title, int _rows, MenuBackground _background)
        {
            super(_title, _rows, _background);
        }
    }
}
