package fr.byxis.fireland.progression.quest;

/**
 * Make items, whatever they are.
 *
 * @param target how many
 */
public record CraftObjective(int target) implements Objective
{
    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.Craft craft ? craft.amount() : 0;
    }
}
