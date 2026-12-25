package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.common.place.BlockPlace;
import java.util.HashSet;
import java.util.Set;

/**
 * How far a player is in a quest.
 *
 * @param quest      the name of the quest
 * @param amount     what was done
 * @param blocks     the blocks already counted, so the same one counts once
 * @param isFinished whether the quest is finished, and so paid
 */
public record QuestProgress(String quest, int amount, Set<BlockPlace> blocks, boolean isFinished)
{
    /**
     * Create a progress that cannot change.
     */
    public QuestProgress
    {
        blocks = Set.copyOf(blocks);
    }

    /**
     * Start a quest.
     *
     * @param _quest the name of the quest
     * @return the progress
     */
    public static QuestProgress start(String _quest)
    {
        return new QuestProgress(_quest, 0, Set.of(), false);
    }

    /**
     * Count an action.
     *
     * @param _objective what the quest asks for
     * @param _action    what the player did
     * @return the new progress, or this one if the action does not count
     */
    public QuestProgress advance(Objective _objective, QuestAction _action)
    {
        int counted = isFinished ? 0 : _objective.count(_action);
        if (counted <= 0)
        {
            return this;
        }
        Set<BlockPlace> used = new HashSet<>(blocks);
        if (_action instanceof QuestAction.UseBlock use && !used.add(use.place()))
        {
            return this;
        }
        if (counted >= _objective.target() - amount)
        {
            return new QuestProgress(quest, _objective.target(), Set.of(), true);
        }
        return new QuestProgress(quest, amount + counted, used, false);
    }
}
