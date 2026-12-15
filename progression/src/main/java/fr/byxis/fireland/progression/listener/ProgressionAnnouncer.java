package fr.byxis.fireland.progression.listener;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.level.LevelReachedEvent;
import fr.byxis.fireland.progression.nation.NationChangedEvent;
import fr.byxis.fireland.progression.nation.NationTexts;
import fr.byxis.fireland.progression.nation.RankName;
import fr.byxis.fireland.progression.nation.RankReachedEvent;
import fr.byxis.fireland.progression.quest.QuestCompletedEvent;
import fr.byxis.fireland.progression.quest.QuestTexts;
import fr.byxis.fireland.progression.quest.QuestsRenewedEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Tell the players what they reached.
 */
public class ProgressionAnnouncer implements Listener
{
    private static final String RANK_SOUND = "minecraft:gun.hud.rangchange";
    private static final String JOY_SOUND = "minecraft:entity.player.levelup";

    private final Messages m_messages;
    private final QuestTexts m_quests;

    /**
     * Create the listener.
     *
     * @param _messages the texts
     * @param _quests   the texts of the quests
     */
    public ProgressionAnnouncer(Messages _messages, QuestTexts _quests)
    {
        this.m_messages = _messages;
        this.m_quests = _quests;
    }

    /**
     * Show a new level.
     *
     * @param _event the level
     */
    @EventHandler
    public void onLevel(LevelReachedEvent _event)
    {
        Player player = _event.getPlayer();
        show(player, m_messages.text(player, ProgressionMessage.LEVEL_REACHED, number("level", _event.getLevel())));
    }

    /**
     * Show a new rank.
     *
     * @param _event the rank
     */
    @EventHandler
    public void onRank(RankReachedEvent _event)
    {
        Player player = _event.getPlayer();
        Component rank = m_messages.text(player, new RankName(_event.getNation(), _event.getRank()));
        show(player, m_messages.text(player, ProgressionMessage.RANK_REACHED, Placeholder.component("rank", rank)));
    }

    /**
     * Tell everyone the new nation of a player.
     *
     * @param _event the choice
     */
    @EventHandler
    public void onNation(NationChangedEvent _event)
    {
        play(_event.getPlayer(), JOY_SOUND);
        for (Player reader : Bukkit.getOnlinePlayers())
        {
            m_messages.info(reader, ProgressionMessage.NATION_JOINED,
                    Placeholder.unparsed("player", _event.getPlayer().getName()),
                    Placeholder.component("nation",
                            m_messages.text(reader, NationTexts.nameOf(_event.getNation()))));
        }
    }

    /**
     * Tell a player that a quest is finished.
     *
     * @param _event the quest
     */
    @EventHandler
    public void onQuest(QuestCompletedEvent _event)
    {
        Player player = _event.getPlayer();
        play(player, JOY_SOUND);
        m_messages.success(player, ProgressionMessage.QUEST_COMPLETED,
                Placeholder.component("quest", m_quests.title(_event.getQuest(), Language.of(player.locale()))));
    }

    /**
     * Tell a player that the quests changed.
     *
     * @param _event the new quests
     */
    @EventHandler
    public void onNewQuests(QuestsRenewedEvent _event)
    {
        if (_event.isBonusGiven())
        {
            m_messages.success(_event.getPlayer(), ProgressionMessage.QUEST_BONUS_GIVEN);
        }
        m_messages.info(_event.getPlayer(), ProgressionMessage.QUEST_NEW);
    }

    private void show(Player _player, Component _text)
    {
        play(_player, RANK_SOUND);
        _player.showTitle(Title.title(Component.empty(), _text));
    }

    private static void play(Player _player, String _sound)
    {
        _player.playSound(_player.getLocation(), _sound, SoundCategory.AMBIENT, 1, 1);
    }
}
