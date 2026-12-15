package fr.byxis.fireland.progression.quest;

/**
 * Enter a region.
 *
 * @param region its name in WorldGuard
 */
public record RegionObjective(String region) implements Objective
{
    @Override
    public int target()
    {
        return 1;
    }

    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.EnterRegion enter && enter.region().equals(region) ? 1 : 0;
    }
}
