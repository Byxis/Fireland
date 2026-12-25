package fr.byxis.fireland.progression.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuFont;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.menu.MenuModel;
import fr.byxis.fireland.core.menu.MenuPanel;
import fr.byxis.fireland.core.menu.MenuText;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.level.LevelProgress;
import fr.byxis.fireland.progression.level.LevelReward;
import fr.byxis.fireland.progression.level.LevelRewards;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.NationDialog;
import fr.byxis.fireland.progression.nation.NationTexts;
import fr.byxis.fireland.progression.nation.Nations;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of the levels, where a player takes the rewards and sees the nation and the rank.
 */
public class LevelMenu
{
    private static final int ROWS = 6;
    private static final int LEVELS_PER_PAGE = (ROWS - 1) * Menu.ROW_SIZE;
    private static final int NATION_SLOT = LEVELS_PER_PAGE + 2;
    private static final int LEVEL_SLOT = LEVELS_PER_PAGE + 4;
    private static final int PREVIOUS_SLOT = LEVELS_PER_PAGE + 6;
    private static final int NEXT_SLOT = LEVELS_PER_PAGE + 7;
    private static final int STEP = 25;
    private static final int FIRST_NUMBER_X = 15;
    private static final int FIRST_NUMBER_Y = 28;
    private static final int FIRST_TILE_X = 8;
    private static final int FIRST_TILE_Y = 18;
    private static final int SLOT_WIDTH = 18;
    private static final String READY_TILE = "\uE000";
    private static final String TAKEN_TILE = "\uE001";
    private static final TextColor LOCKED_COLOR = TextColor.color(0x7A6A5A);
    private static final TextColor READY_COLOR = TextColor.color(0xFFD84A);
    private static final TextColor TAKEN_COLOR = TextColor.color(0x7ED957);

    private final Levels m_levels;
    private final LevelRewards m_rewards;
    private final Nations m_nations;
    private final NationDialog m_dialog;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _levels   the levels
     * @param _rewards  gives the rewards
     * @param _nations  the nations
     * @param _dialog   changes the nation
     * @param _messages the texts
     */
    public LevelMenu(Levels _levels, LevelRewards _rewards, Nations _nations, NationDialog _dialog, Messages _messages)
    {
        this.m_levels = _levels;
        this.m_rewards = _rewards;
        this.m_nations = _nations;
        this.m_dialog = _dialog;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the page of the next level of the player.
     *
     * @param _player the player
     * @param _back   opens the previous menu, or null if there is none
     */
    public void open(Player _player, @Nullable Consumer<MenuClick> _back)
    {
        int next = Math.min(m_levels.levelOf(_player), m_levels.curve().maximum() - 1);
        openPage(_player, next / LEVELS_PER_PAGE, _back);
    }

    private void openPage(Player _player, int _page, @Nullable Consumer<MenuClick> _back)
    {
        int first = _page * LEVELS_PER_PAGE + 1;
        int last = Math.min(first + LEVELS_PER_PAGE - 1, m_levels.curve().maximum());
        Menu menu = new Menu(text(_player, ProgressionMessage.LEVEL_TITLE,
                number("level", m_levels.levelOf(_player))), ROWS, new MenuPanel(ROWS, texts(_player, first, last)));
        if (_back == null)
        {
            m_layout.apply(menu, _player);
        }
        else
        {
            m_layout.apply(menu, _player, _back);
        }
        for (int level = first; level <= last; level++)
        {
            menu.set(level - first, levelButton(_player, level, _page, _back));
        }
        menu.set(NATION_SLOT, nationButton(_player));
        menu.set(LEVEL_SLOT, MenuButton.decoration(MenuIcon.of(Material.EXPERIENCE_BOTTLE,
                text(_player, ProgressionMessage.LEVEL_NAME, number("level", m_levels.levelOf(_player))),
                experience(_player), text(_player, ProgressionMessage.LEVEL_HELP)), new MenuModel("level_info")));
        if (_page > 0)
        {
            menu.set(PREVIOUS_SLOT, new MenuButton(MenuIcon.of(Material.ARROW,
                    text(_player, ProgressionMessage.LEVEL_PREVIOUS)),
                    click -> openPage(click.player(), _page - 1, _back), MenuModel.PREVIOUS_PAGE));
        }
        if (last < m_levels.curve().maximum())
        {
            menu.set(NEXT_SLOT, new MenuButton(MenuIcon.of(Material.ARROW,
                    text(_player, ProgressionMessage.LEVEL_NEXT)),
                    click -> openPage(click.player(), _page + 1, _back), MenuModel.NEXT_PAGE));
        }
        menu.open(_player);
    }

    private MenuButton levelButton(Player _player, int _level, int _page, @Nullable Consumer<MenuClick> _back)
    {
        boolean isReached = m_levels.levelOf(_player) >= _level;
        boolean isTaken = m_rewards.isTaken(_player, _level);
        List<Component> lines = describe(_player, m_rewards.rewardOf(_level));
        if (isReached)
        {
            lines.add(text(_player, isTaken ? ProgressionMessage.LEVEL_TAKEN : ProgressionMessage.LEVEL_TAKE));
        }
        Component name = text(_player, ProgressionMessage.LEVEL_NAME, number("level", _level));
        return new MenuButton(MenuIcon.of(iconOf(_level, isReached), name, lines.toArray(Component[]::new)), click ->
        {
            LevelRewards.Result result = m_rewards.claim(click.player(), _level);
            if (result == LevelRewards.Result.GIVEN)
            {
                m_messages.success(click.player(), result, number("level", _level));
                openPage(click.player(), _page, _back);
            }
            else
            {
                m_messages.error(click.player(), result);
            }
        }, modelOf(_level, isReached, isTaken));
    }

    private List<MenuText> texts(Player _player, int _first, int _last)
    {
        return Stream.concat(tiles(_player, _first, _last).stream(), numbers(_player, _first, _last).stream()).toList();
    }

    private List<MenuText> tiles(Player _player, int _first, int _last)
    {
        return IntStream.rangeClosed(_first, Math.min(_last, m_levels.levelOf(_player))).mapToObj(level ->
        {
            int slot = level - _first;
            return new MenuText(MenuFont.TILES, FIRST_TILE_X + slot % Menu.ROW_SIZE * SLOT_WIDTH,
                    FIRST_TILE_Y + slot / Menu.ROW_SIZE * SLOT_WIDTH,
                    m_rewards.isTaken(_player, level) ? TAKEN_TILE : READY_TILE, NamedTextColor.WHITE);
        }).toList();
    }

    private List<MenuText> numbers(Player _player, int _first, int _last)
    {
        int reached = m_levels.levelOf(_player);
        return IntStream.rangeClosed(_first, _last).mapToObj(level ->
        {
            int slot = level - _first;
            TextColor color = level > reached ? LOCKED_COLOR
                    : m_rewards.isTaken(_player, level) ? TAKEN_COLOR : READY_COLOR;
            return MenuText.centered(MenuFont.DIGITS, FIRST_NUMBER_X + slot % Menu.ROW_SIZE * SLOT_WIDTH,
                    FIRST_NUMBER_Y + slot / Menu.ROW_SIZE * SLOT_WIDTH, String.valueOf(level), color);
        }).toList();
    }

    private static MenuModel modelOf(int _level, boolean _isReached, boolean _isTaken)
    {
        String state = !_isReached ? "locked" : _isTaken ? "taken" : "ready";
        return new MenuModel((_level % STEP == 0 ? "level_big_" : "level_") + state);
    }

    private static Material iconOf(int _level, boolean _isReached)
    {
        if (_level % STEP == 0)
        {
            return _isReached ? Material.DIAMOND_BLOCK : Material.COAL_BLOCK;
        }
        return _isReached ? Material.DIAMOND : Material.COAL;
    }

    private List<Component> describe(Player _player, LevelReward _reward)
    {
        List<Component> lines = new ArrayList<>();
        lines.add(text(_player, ProgressionMessage.LEVEL_MONEY, number("amount", _reward.money())));
        if (_reward.tokens() > 0)
        {
            lines.add(text(_player, ProgressionMessage.LEVEL_TOKENS, number("amount", _reward.tokens())));
        }
        if (_reward.item() != null)
        {
            lines.add(text(_player, ProgressionMessage.LEVEL_ITEM));
        }
        if (_reward.pet() != null)
        {
            lines.add(text(_player, ProgressionMessage.LEVEL_PET));
        }
        return lines;
    }

    private Component experience(Player _player)
    {
        LevelProgress progress = m_levels.progressOf(_player);
        if (progress.level() >= m_levels.curve().maximum())
        {
            return text(_player, ProgressionMessage.LEVEL_MAXIMUM);
        }
        return text(_player, ProgressionMessage.LEVEL_EXPERIENCE, number("experience", progress.experience()),
                number("next", m_levels.curve().pointsToLeave(progress.level())));
    }

    private MenuButton nationButton(Player _player)
    {
        Nation nation = m_nations.nationOf(_player);
        List<Component> lines = new ArrayList<>();
        lines.add(text(_player, ProgressionMessage.NATION_RANK,
                Placeholder.component("rank", text(_player, m_nations.rankNameOf(_player)))));
        m_nations.killsOfNextRank(_player).ifPresent(next -> lines.add(text(_player, ProgressionMessage.NATION_KILLS,
                number("kills", m_nations.allegianceOf(_player).kills()), number("next", next))));
        lines.add(text(_player, ProgressionMessage.NATION_CHANGE));
        Component name = text(_player, ProgressionMessage.NATION_CURRENT,
                Placeholder.component("nation", text(_player, NationTexts.nameOf(nation))));
        return new MenuButton(MenuIcon.of(bannerOf(nation), name, lines.toArray(Component[]::new)), click ->
        {
            click.player().closeInventory();
            m_dialog.open(click.player());
        }, new MenuModel("nation_" + nation.name().toLowerCase(Locale.ROOT)));
    }

    private static Material bannerOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> Material.GREEN_BANNER;
            case OUTCASTS -> Material.RED_BANNER;
            case NEUTRAL -> Material.WHITE_BANNER;
        };
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }
}
