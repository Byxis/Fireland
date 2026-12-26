package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuBoard;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuDrawing;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuPages;
import fr.byxis.fireland.core.menu.MenuSign;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.file.NestSettings;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.reward.Completions;
import fr.byxis.fireland.nest.reward.Rewards;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Every nest, from the easiest to the hardest, with what the player can still receive this week.
 */
public class CalendarMenu
{
    private static final int ROWS = 6;
    private static final int PAGE_SIZE = 15;
    private static final int PREVIOUS_COLUMN = 6;
    private static final int NEXT_COLUMN = 7;
    private static final int SKULLS_Y = 2;
    private static final int TOKENS_Y = 9;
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
    private final MenuPages m_pages;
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
        this.m_pages = new MenuPages(_messages, PAGE_SIZE, PREVIOUS_COLUMN, NEXT_COLUMN);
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
        List<Nest> all = m_nests.all();
        List<Nest> nests = m_pages.shown(all, _page);
        List<MenuText> texts = IntStream.range(0, nests.size()).boxed()
                .flatMap(index -> drawing(_player, nests.get(index), index).stream()).toList();
        Menu menu = new Menu(m_texts.of(_player, NestMessage.CALENDAR_TITLE), ROWS,
                new MenuDrawing("nest_calendar", m_messages.languageOf(_player), texts));
        m_layout.apply(menu, _player, _back);
        for (int slot = 0; slot < nests.size(); slot++)
        {
            Nest nest = nests.get(slot);
            menu.set(slot, MenuBoard.card(slot), MenuButton.decoration(MenuIcon.of(nest.icon(),
                    m_texts.of(_player, NestMessage.CALENDAR_NEST, m_texts.name(_player, nest)), lines(_player, nest))));
        }
        m_pages.addArrows(menu, _player, _page, m_pages.hasNext(all.size(), _page),
                (reader, page) -> openPage(reader, page, _back));
        menu.open(_player);
    }

    private List<MenuText> drawing(Player _player, Nest _nest, int _index)
    {
        Instant now = m_clock.instant();
        int left = MenuBoard.detailsX(_index);
        int top = MenuBoard.top(_index);
        List<MenuText> texts = new ArrayList<>();
        texts.add(boardOf(availability(_nest)).at(_index));
        texts.add(MenuSign.SKULL.repeated(skullsOf(_nest.rating()), left, top + SKULLS_Y, colorOf(_nest.rating())));
        boolean isDue = m_rewards.completionsOf(_player.getUniqueId()).isRewardDue(_nest.id(), m_settings.rewardDelay(), now);
        int signX = left;
        if (_nest.reward().tokens() > 0)
        {
            MenuText tokens = new MenuText(MenuFont.DIGITS, left, top + TOKENS_Y, String.valueOf(_nest.reward().tokens()),
                    isDue ? TOKENS_COLOR : TAKEN_COLOR);
            texts.add(tokens);
            signX = tokens.end();
        }
        if (!isDue)
        {
            texts.add(MenuSign.CHECK.at(signX, top + TOKENS_Y, DONE_COLOR));
        }
        else if (_nest.reward().tokens() > 0)
        {
            texts.add(MenuSign.TOKEN.at(signX, top + TOKENS_Y, NamedTextColor.WHITE));
        }
        return texts;
    }

    private static MenuBoard boardOf(NestMessage _availability)
    {
        return switch (_availability)
        {
            case CALENDAR_OPEN -> MenuBoard.OPEN;
            case CALENDAR_OCCUPIED -> MenuBoard.OCCUPIED;
            default -> MenuBoard.CLOSED;
        };
    }

    private Component[] lines(Player _player, Nest _nest)
    {
        Instant now = m_clock.instant();
        List<Component> lines = new ArrayList<>();
        lines.add(m_texts.of(_player, availability(_nest)));
        lines.add(m_texts.of(_player, NestMessage.CALENDAR_RATING, Placeholder.component("rating", skulls(_nest.rating()))));
        if (_nest.reward().tokens() > 0)
        {
            lines.add(m_texts.of(_player, NestMessage.CALENDAR_TOKENS,
                    Placeholders.number("tokens", _nest.reward().tokens())));
        }
        lines.add(rewardState(_player, _nest, now));
        return lines.toArray(Component[]::new);
    }

    private NestMessage availability(Nest _nest)
    {
        if (!_nest.isOpen())
        {
            return NestMessage.CALENDAR_CLOSED;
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
