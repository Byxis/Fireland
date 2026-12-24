package fr.byxis.fireland.nest.menu;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Messages;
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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Every nest, from the easiest to the hardest, with what the player can still receive this week.
 */
public class CalendarMenu
{
    private static final int ROWS = 6;
    private static final int SKULLS_PER_COLOR = 3;
    private static final List<NamedTextColor> SKULL_COLORS = List.of(NamedTextColor.GREEN, NamedTextColor.YELLOW,
            NamedTextColor.RED, NamedTextColor.DARK_RED);

    private final Nests m_nests;
    private final ExpeditionService m_expeditions;
    private final Rewards m_rewards;
    private final NestSettings m_settings;
    private final NestTexts m_texts;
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
        Menu menu = new Menu(m_texts.of(_player, NestMessage.CALENDAR_TITLE), ROWS);
        m_layout.apply(menu, _player, _back);
        List<Nest> nests = m_nests.all().stream().limit((ROWS - 1) * Menu.ROW_SIZE).toList();
        for (int slot = 0; slot < nests.size(); slot++)
        {
            Nest nest = nests.get(slot);
            menu.set(slot, MenuButton.decoration(MenuIcon.of(nest.icon(),
                    m_texts.of(_player, NestMessage.CALENDAR_NEST, NestTexts.name(_player, nest)), lines(_player, nest))));
        }
        menu.open(_player);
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
        int color = (_rating - 1) / SKULLS_PER_COLOR;
        int amount = (_rating - 1) % SKULLS_PER_COLOR + 1;
        return Component.text("\u2620".repeat(amount), SKULL_COLORS.get(color));
    }
}
