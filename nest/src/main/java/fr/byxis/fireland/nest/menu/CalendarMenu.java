package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.common.message.Placeholders;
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
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestSettings;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.reward.Completions;
import fr.byxis.fireland.nest.reward.Rewards;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Every nest, from the easiest to the hardest, with what the player can still receive this week.
 */
public class CalendarMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = 15;
    private static final int CARDS_PER_ROW = 3;
    private static final int CARD_COLUMNS = 3;
    private static final int PREVIOUS_SLOT = 51;
    private static final int NEXT_SLOT = 52;
    private static final int BOARD_X = 8;
    private static final int BOARD_Y = 18;
    private static final int SKULLS_Y = 20;
    private static final int TOKENS_Y = 27;
    private static final int INFO_X = 27;
    private static final int CARD_WIDTH = 54;
    private static final int CARD_HEIGHT = 18;
    private static final String OPEN_BOARD = "\uE000";
    private static final String CLOSED_BOARD = "\uE001";
    private static final String OCCUPIED_BOARD = "\uE002";
    private static final String SKULL_SIGN = "\uE000";
    private static final String DONE_SIGN = "\uE001";
    private static final String TOKEN_SIGN = "\uE002";
    private static final TextColor TOKENS_COLOR = TextColor.color(0x55FFFF);
    private static final TextColor DONE_COLOR = TextColor.color(0x7ED957);
    private static final TextColor TAKEN_COLOR = TextColor.color(0x7A7A7A);
    private static final int SKULLS_PER_COLOR = 3;
    private static final List<NamedTextColor> SKULL_COLORS = List.of(NamedTextColor.GREEN, NamedTextColor.YELLOW,
            NamedTextColor.RED, NamedTextColor.DARK_RED);

    private final Nests m_nests;
    private final ExpeditionService m_expeditions;
    private final Rewards m_rewards;
    private final NestSettings m_settings;
    private final NestTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;
    private final InstantSource m_clock;

    /**
     * Create the menu.
     *
     * @param _nests       the nests
     * @param _expeditions the groups
     * @param _rewards     what the players already did
     * @param _settings    the delay between two rewards
     * @param _messages    the texts
     * @param _clock       the current time
     */
    public CalendarMenu(Nests _nests, ExpeditionService _expeditions, Rewards _rewards, NestSettings _settings,
            Messages _messages, InstantSource _clock)
    {
        this.m_nests = _nests;
        this.m_expeditions = _expeditions;
        this.m_rewards = _rewards;
        this.m_settings = _settings;
        this.m_texts = new NestTexts(_messages);
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
        this.m_clock = _clock;
    }

    /**
     * Show the menu.
     *
     * @param _player who reads it
     * @param _back   opens the previous menu
     */
    public void open(Player _player, Consumer<MenuClick> _back)
    {
        openPage(_player, 0, _back);
    }

    private void openPage(Player _player, int _page, Consumer<MenuClick> _back)
    {
        List<Nest> nests = m_nests.all().stream().skip((long) _page * PAGE_SIZE).limit(PAGE_SIZE).toList();
        List<MenuText> texts = IntStream.range(0, nests.size()).boxed()
                .flatMap(index -> drawing(_player, nests.get(index), index).stream()).toList();
        Menu menu = new Menu(m_texts.of(_player, NestMessage.CALENDAR_TITLE), ROWS,
                new MenuDrawing("nest_calendar", m_messages.languageOf(_player), texts));
        m_layout.apply(menu, _player, _back);
        for (int slot = 0; slot < nests.size(); slot++)
        {
            Nest nest = nests.get(slot);
            int first = slot * CARD_COLUMNS;
            menu.set(slot, new MenuCard(first, CARD_COLUMNS, 1, first, true), MenuButton.decoration(MenuIcon.of(nest.icon(),
                    m_texts.of(_player, NestMessage.CALENDAR_NEST, NestTexts.name(_player, nest)), lines(_player, nest))));
        }
        if (_page > 0)
        {
            menu.set(PREVIOUS_SLOT, new MenuButton(MenuIcon.of(Material.ARROW,
                    m_texts.of(_player, EconomyMessage.PREVIOUS_PAGE)),
                    click -> openPage(click.player(), _page - 1, _back), MenuModel.PREVIOUS_PAGE));
        }
        if (m_nests.all().size() > (_page + 1) * PAGE_SIZE)
        {
            menu.set(NEXT_SLOT, new MenuButton(MenuIcon.of(Material.ARROW, m_texts.of(_player, EconomyMessage.NEXT_PAGE)),
                    click -> openPage(click.player(), _page + 1, _back), MenuModel.NEXT_PAGE));
        }
        menu.open(_player);
    }

    private List<MenuText> drawing(Player _player, Nest _nest, int _index)
    {
        Instant now = m_clock.instant();
        int left = _index % CARDS_PER_ROW * CARD_WIDTH;
        int top = _index / CARDS_PER_ROW * CARD_HEIGHT;
        List<MenuText> texts = new ArrayList<>();
        texts.add(new MenuText(MenuFont.BOARDS, BOARD_X + left, BOARD_Y + top, boardOf(availability(_nest, now)),
                NamedTextColor.WHITE));
        texts.add(new MenuText(MenuFont.SIGNS, INFO_X + left, SKULLS_Y + top, SKULL_SIGN.repeat(skullsOf(_nest.rating())),
                colorOf(_nest.rating())));
        boolean isDue = m_rewards.completionsOf(_player.getUniqueId()).isRewardDue(_nest.id(), m_settings.rewardDelay(), now);
        int signX = INFO_X + left;
        if (_nest.reward().tokens() > 0)
        {
            MenuText tokens = new MenuText(MenuFont.DIGITS, signX, TOKENS_Y + top, String.valueOf(_nest.reward().tokens()),
                    isDue ? TOKENS_COLOR : TAKEN_COLOR);
            texts.add(tokens);
            signX = tokens.end();
        }
        if (!isDue)
        {
            texts.add(new MenuText(MenuFont.SIGNS, signX, TOKENS_Y + top, DONE_SIGN, DONE_COLOR));
        }
        else if (_nest.reward().tokens() > 0)
        {
            texts.add(new MenuText(MenuFont.SIGNS, signX, TOKENS_Y + top, TOKEN_SIGN, NamedTextColor.WHITE));
        }
        return texts;
    }

    private static String boardOf(NestMessage _availability)
    {
        return switch (_availability)
        {
            case CALENDAR_OPEN -> OPEN_BOARD;
            case CALENDAR_OCCUPIED -> OCCUPIED_BOARD;
            default -> CLOSED_BOARD;
        };
    }

    private Component[] lines(Player _player, Nest _nest)
    {
        Instant now = m_clock.instant();
        List<Component> lines = new ArrayList<>();
        lines.add(m_texts.of(_player, availability(_nest, now)));
        if (!_nest.opening().days().isEmpty())
        {
            lines.add(m_texts.of(_player, NestMessage.CALENDAR_DAYS,
                    Placeholder.unparsed("days", days(_player, _nest))));
        }
        lines.add(m_texts.of(_player, NestMessage.CALENDAR_RATING, Placeholder.component("rating", skulls(_nest.rating()))));
        if (_nest.reward().tokens() > 0)
        {
            lines.add(m_texts.of(_player, NestMessage.CALENDAR_TOKENS,
                    Placeholders.number("tokens", _nest.reward().tokens())));
        }
        lines.add(rewardState(_player, _nest, now));
        return lines.toArray(Component[]::new);
    }

    private NestMessage availability(Nest _nest, Instant _now)
    {
        if (!_nest.isOpen())
        {
            return NestMessage.CALENDAR_CLOSED;
        }
        if (!_nest.opening().isOpenAt(_now))
        {
            return NestMessage.CALENDAR_NOT_TODAY;
        }
        return m_expeditions.in(_nest.id()).isPresent() ? NestMessage.CALENDAR_OCCUPIED : NestMessage.CALENDAR_OPEN;
    }

    private Component rewardState(Player _player, Nest _nest, Instant _now)
    {
        Completions completions = m_rewards.completionsOf(_player.getUniqueId());
        if (completions.isRewardDue(_nest.id(), m_settings.rewardDelay(), _now))
        {
            return m_texts.of(_player, NestMessage.CALENDAR_REWARD_DUE);
        }
        Instant next = completions.in(_nest.id()).orElseThrow().lastReward().plus(m_settings.rewardDelay());
        return m_texts.of(_player, NestMessage.CALENDAR_REWARD_LATER,
                m_texts.time(_player, Duration.between(_now, next)));
    }

    private static String days(Player _player, Nest _nest)
    {
        return _nest.opening().days().stream().sorted()
                .map((DayOfWeek day) -> day.getDisplayName(TextStyle.FULL, _player.locale()))
                .collect(Collectors.joining(", "));
    }

    private static Component skulls(int _rating)
    {
        return Component.text("\u2620".repeat(skullsOf(_rating)), colorOf(_rating));
    }

    private static int skullsOf(int _rating)
    {
        return (_rating - 1) % SKULLS_PER_COLOR + 1;
    }

    private static NamedTextColor colorOf(int _rating)
    {
        return SKULL_COLORS.get((_rating - 1) / SKULLS_PER_COLOR);
    }
}
