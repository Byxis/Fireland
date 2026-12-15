package fr.byxis.fireland.progression.listener;

import fr.byxis.fireland.progression.level.ExperienceFile;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.nation.Enemy;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.progression.quest.QuestAction;
import fr.byxis.fireland.progression.quest.Quests;
import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/**
 * Count the creatures of MythicMobs that the players kill. Only the creatures of {@code experience.yml} count for the
 * level and the rank.
 */
public class CreatureKills
{
    private final ExperienceFile m_experience;
    private final Levels m_levels;
    private final Nations m_nations;
    private final Quests m_quests;
    private final Logger m_logger;
    private final Set<String> m_unknown = new HashSet<>();

    /**
     * Create the service.
     *
     * @param _experience the points of each creature
     * @param _levels     the levels
     * @param _nations    the nations
     * @param _quests     the quests
     * @param _logger     receives the creatures without points, once each
     */
    public CreatureKills(ExperienceFile _experience, Levels _levels, Nations _nations, Quests _quests, Logger _logger)
    {
        this.m_experience = _experience;
        this.m_levels = _levels;
        this.m_nations = _nations;
        this.m_quests = _quests;
        this.m_logger = _logger;
    }

    /**
     * Count a creature.
     *
     * @param _player who killed it
     * @param _type   its name in MythicMobs
     */
    public void count(Player _player, String _type)
    {
        m_quests.record(_player, new QuestAction.Kill(_type));
        m_experience.creature(_type).ifPresentOrElse(gain ->
        {
            m_levels.addExperience(_player, gain);
            m_nations.countKill(_player, Enemy.INFECTED);
        }, () ->
        {
            if (m_unknown.add(_type))
            {
                m_logger.log(Level.INFO, "The creature {0} gives no experience, because it is not in experience.yml",
                        _type);
            }
        });
    }
}
