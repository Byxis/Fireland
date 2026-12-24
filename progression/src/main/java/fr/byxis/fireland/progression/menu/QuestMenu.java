package fr.byxis.fireland.progression.menu;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.menu.Menu;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.menu.MenuClick;
import fr.byxis.fireland.core.menu.MenuIcon;
import fr.byxis.fireland.core.menu.MenuLayout;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.quest.DailyQuests;
import fr.byxis.fireland.progression.quest.Quest;
import fr.byxis.fireland.progression.quest.QuestBonus;
import fr.byxis.fireland.progression.quest.QuestFile;
import fr.byxis.fireland.progression.quest.QuestProgress;
import fr.byxis.fireland.progression.quest.QuestTexts;
import fr.byxis.fireland.progression.quest.Quests;
import java.util.function.Consumer;
import net.kyori.adventure.text.Component;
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
        Menu menu = new Menu(text(_player, ProgressionMessage.QUEST_TITLE), ROWS);
        if (_back == null)
        {
            m_layout.apply(menu, _player);
        }
        else
        {
            m_layout.apply(menu, _player, _back);
        }
        DailyQuests quests = m_quests.of(_player);
        for (int i = 0; i < quests.quests().size(); i++)
        {
            menu.set(FIRST_QUEST_SLOT + 2 * i, questButton(_player, quests.quests().get(i)));
        }
        menu.set(BONUS_SLOT, bonusButton(_player, quests, _back));
        menu.open(_player);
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
                reward(_player, quest.money(), quest.tokens()), state));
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
                    });
        }
        return MenuButton.decoration(MenuIcon.of(Material.BARRIER, name, reward,
                text(_player, _quests.isBonusTaken() ? ProgressionMessage.QUEST_BONUS_TAKEN
                        : ProgressionMessage.QUEST_BONUS_LOCKED)));
    }

    private Component reward(Player _player, int _money, int _tokens)
    {
        return text(_player, ProgressionMessage.QUEST_REWARD, number("money", _money), number("tokens", _tokens));
    }

    private Component text(Player _player, MessageKey _key, TagResolver... _values)
    {
        return m_messages.text(_player, _key, _values);
    }
}
