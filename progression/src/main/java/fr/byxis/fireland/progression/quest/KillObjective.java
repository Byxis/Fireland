package fr.byxis.fireland.progression.quest;

/**
 * Kill creatures of one type.
 *
 * @param type   its name in MythicMobs
 * @param target how many
 */
public record KillObjective(String type, int target) implements Objective
{
    @Override
    public int count(QuestAction _action)
    {
        return _action instanceof QuestAction.Kill kill && kill.type().equals(type) ? 1 : 0;
    }
}
