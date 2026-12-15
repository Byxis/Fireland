package fr.byxis.fireland.progression.quest;

/**
 * Earn money in the shops.
 *
 * @param target the total
 */
public record SellObjective(int target) implements Objective
{
    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.Sell sell ? sell.money() : 0;
    }
}
