package fr.byxis.fireland.progression.quest;

import fr.byxis.fireland.common.place.BlockPlace;

/**
 * Touch one precise block.
 *
 * @param place where it is
 */
public record PlaceObjective(BlockPlace place) implements Objective
{
    @Override
    public int target()
    {
        return 1;
    }

    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.UseBlock use && use.place().equals(place) ? 1 : 0;
    }
}
