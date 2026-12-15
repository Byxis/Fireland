package fr.byxis.fireland.progression.quest;

/**
 * What a quest asks for. Each kind of quest is one class.
 */
public interface Objective
{
    /**
     * Get the amount that finishes the quest.
     *
     * @return the amount
     */
    int target();

    /**
     * Tell how much an action counts.
     *
     * @param _action what the player did
     * @return the amount, 0 if the quest asks for something else
     */
    int count(QuestAction _action);
}
