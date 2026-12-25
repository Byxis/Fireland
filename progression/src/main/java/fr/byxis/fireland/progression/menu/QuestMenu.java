package fr.byxis.fireland.progression.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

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
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.quest.BlockObjective;
import fr.byxis.fireland.progression.quest.BuyObjective;
import fr.byxis.fireland.progression.quest.CraftObjective;
import fr.byxis.fireland.progression.quest.DailyQuests;
import fr.byxis.fireland.progression.quest.KillObjective;
import fr.byxis.fireland.progression.quest.Objective;
import fr.byxis.fireland.progression.quest.PlaceObjective;
import fr.byxis.fireland.progression.quest.Quest;
import fr.byxis.fireland.progression.quest.QuestBonus;
import fr.byxis.fireland.progression.quest.QuestFile;
import fr.byxis.fireland.progression.quest.QuestProgress;
import fr.byxis.fireland.progression.quest.QuestTexts;
import fr.byxis.fireland.progression.quest.Quests;
import fr.byxis.fireland.progression.quest.RegionObjective;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The menu of the quests of the day.
 */
public class QuestMenu
{
    private static final int ROWS = 4;
    private static final int FIRST_QUEST_SLOT = Menu.ROW_SIZE + 1;
    private static final int BONUS_SLOT = (ROWS - 1) * Menu.ROW_SIZE + 4;
    private static final List<MenuCard> QUEST_CARDS = Stream.of(0, 2, 5, 7)
            .map(slot -> new MenuCard(slot, 2, 3, slot + Menu.ROW_SIZE)).toList();
    private static final MenuCard BONUS_CARD = new MenuCard(4, 1, 3, 4 + 2 * Menu.ROW_SIZE);
    private static final int CARD_CENTER_X = 25;
    private static final int PROGRESS_Y = 57;
    private static final TextColor PROGRESS_COLOR = TextColor.color(0xF2C860);
    private static final TextColor FINISHED_COLOR = TextColor.color(0x7ED957);
    private static final int PERCENT = 100;
    private static final int SLOT_WIDTH = 18;

    private final Quests m_quests;
    private final QuestFile m_file;
    private final QuestTexts m_texts;
    private final Messages m_messages;
    private final MenuLayout m_layout;

    /**
     * Create the menu.
     *
     * @param _quests   the quests of the players
     * @param _file     what each quest asks for and gives
     * @param _texts    the texts of the quests
     * @param _messages the other texts
     */
    public QuestMenu(Quests _quests, QuestFile _file, QuestTexts _texts, Messages _messages)
    {
        this.m_quests = _quests;
        this.m_file = _file;
        this.m_texts = _texts;
        this.m_messages = _messages;
        this.m_layout = new MenuLayout(_messages);
    }

    /**
     * Show the quests.
     *
     * @param _player the player
     * @param _back   opens the previous menu, or null if there is none
     */
    public void open(Player _player, @Nullable Consumer<MenuClick> _back)
    {
        DailyQuests quests = m_quests.of(_player);
        Menu menu = new Menu(text(_player, ProgressionMessage.QUEST_TITLE), ROWS,
                new MenuDrawing("quests", m_messages.languageOf(_player), progressOf(quests.quests())));
        if (_back == null)
        {
            m_layout.apply(menu, _player);
        }
        else
        {
            m_layout.apply(menu, _player, _back);
        }
        for (int i = 0; i < Math.min(QUEST_CARDS.size(), quests.quests().size()); i++)
        {
            menu.set(FIRST_QUEST_SLOT + 2 * i, QUEST_CARDS.get(i), questButton(_player, quests.quests().get(i)));
        }
        menu.set(BONUS_SLOT, BONUS_CARD, bonusButton(_player, quests, _back));
        menu.open(_player);
    }

    private List<MenuText> progressOf(List<QuestProgress> _quests)
    {
        List<MenuText> texts = new ArrayList<>();
        for (int i = 0; i < Math.min(QUEST_CARDS.size(), _quests.size()); i++)
        {
            QuestProgress progress = _quests.get(i);
            int target = m_file.book().get(progress.quest()).objective().target();
            int percent = progress.isFinished() ? PERCENT : progress.amount() * PERCENT / target;
            texts.add(MenuText.centered(MenuFont.TEXT, CARD_CENTER_X + QUEST_CARDS.get(i).slot() * SLOT_WIDTH, PROGRESS_Y,
                    percent + "%", progress.isFinished() ? FINISHED_COLOR : PROGRESS_COLOR));
        }
        return texts;
    }

    private static MenuModel modelOf(Objective _objective)
    {
        String action = switch (_objective)
        {
            case KillObjective kill -> "kill";
            case BlockObjective block -> "block";
            case PlaceObjective place -> "place";
            case RegionObjective region -> "region";
            case CraftObjective craft -> "craft";
            case BuyObjective buy -> "buy";
            default -> "sell";
        };
        return new MenuModel("quest_" + action);
    }

    private MenuButton questButton(Player _player, QuestProgress _progress)
    {
        Quest quest = m_file.book().get(_progress.quest());
        Language language = m_messages.languageOf(_player);
        Component state = _progress.isFinished() ? text(_player, ProgressionMessage.QUEST_FINISHED)
                : text(_player, ProgressionMessage.QUEST_PROGRESS, number("amount", _progress.amount()),
                        number("target", quest.objective().target()));
        return MenuButton.decoration(MenuIcon.of(
                _progress.isFinished() ? Material.GLOW_ITEM_FRAME : Material.ITEM_FRAME,
                m_texts.title(quest, language), m_texts.description(quest, language),
                reward(_player, quest.money(), quest.tokens()), state),
                _progress.isFinished() ? MenuModel.DONE : modelOf(quest.objective()));
    }

    private MenuButton bonusButton(Player _player, DailyQuests _quests, @Nullable Consumer<MenuClick> _back)
    {
        QuestBonus bonus = m_file.bonus();
        Component name = text(_player, ProgressionMessage.QUEST_BONUS);
        Component reward = reward(_player, bonus.money(), bonus.tokens());
        if (_quests.isBonusReady())
        {
            return new MenuButton(MenuIcon.of(Material.CHEST, name, reward,
                    text(_player, ProgressionMessage.QUEST_BONUS_TAKE)), click ->
                    {
                        if (m_quests.takeBonus(click.player()))
                        {
                            m_messages.success(click.player(), ProgressionMessage.QUEST_BONUS_GIVEN);
                        }
                        open(click.player(), _back);
                    }, new MenuModel("bonus_ready"));
        }
        return MenuButton.decoration(MenuIcon.of(Material.BARRIER, name, reward,
                text(_player, _quests.isBonusTaken() ? ProgressionMessage.QUEST_BONUS_TAKEN
                        : ProgressionMessage.QUEST_BONUS_LOCKED)),
                new MenuModel(_quests.isBonusTaken() ? "bonus_taken" : "bonus_closed"));
    }

    private Component reward(Player _player, int _money, int _tokens)
    {
        if (_tokens == 0)
        {
            return text(_player, ProgressionMessage.QUEST_REWARD_MONEY, number("money", _money));
        }
        return text(_player, ProgressionMessage.QUEST_REWARD, number("money", _money), number("tokens", _tokens));
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }
}
