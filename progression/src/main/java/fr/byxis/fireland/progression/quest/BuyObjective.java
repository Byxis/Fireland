package fr.byxis.fireland.progression.quest;

/**
 * Spend money in the shops.
 *
 * @param target the total
 */
public record BuyObjective(int target) implements Objective
{
    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.Buy buy ? buy.money() : 0;
    }
}
