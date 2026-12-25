package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.progression.level.LevelReachedEvent;
import fr.byxis.fireland.progression.nation.NationChangedEvent;
import fr.byxis.fireland.progression.nation.RankReachedEvent;
import fr.byxis.fireland.progression.quest.QuestCompletedEvent;
import java.math.BigDecimal;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Keep how fast the players progress, which nation they choose and which quests they finish.
 */
public class ProgressionFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public ProgressionFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a new level. Several levels at once give one fact, with the highest.
     *
     * @param _event the new level
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onLevelReached(LevelReachedEvent _event)
    {
        m_facts.record(ProgressionFactType.LEVEL_REACHED, _event.getPlayer(), null, BigDecimal.valueOf(_event.getLevel()));
    }

    /**
     * Record the choice of a nation.
     *
     * @param _event the choice
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onNationChanged(NationChangedEvent _event)
    {
        m_facts.record(ProgressionFactType.NATION_CHOSEN, _event.getPlayer(), _event.getNation().name());
    }

    /**
     * Record a new rank.
     *
     * @param _event the new rank
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onRankReached(RankReachedEvent _event)
    {
        m_facts.record(ProgressionFactType.RANK_REACHED, _event.getPlayer(), _event.getNation().name(),
                BigDecimal.valueOf(_event.getRank()));
    }

    /**
     * Record a finished quest.
     *
     * @param _event the quest
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuestCompleted(QuestCompletedEvent _event)
    {
        m_facts.record(ProgressionFactType.QUEST_COMPLETED, _event.getPlayer(), _event.getQuest().id());
    }
}
