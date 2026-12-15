package fr.byxis.fireland.progression.player;

import fr.byxis.fireland.progression.level.LevelProgress;
import fr.byxis.fireland.progression.nation.Allegiance;
import fr.byxis.fireland.progression.quest.DailyQuests;
import java.util.HashSet;
import java.util.Set;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that the module stores for a player. It is saved at once, so a finished quest and its experience are
 * never separated.
 *
 * @param level      the level and the experience
 * @param allegiance the nation and the kills that count for the rank
 * @param rewards    the levels whose reward was taken
 * @param quests     the quests of the day, or null before the first ones
 * @param victims    the players killed today
 */
public record PlayerProgress(LevelProgress level, Allegiance allegiance, Set<Integer> rewards,
        @Nullable DailyQuests quests, Victims victims)
{
    /** A new player. */
    public static final PlayerProgress START =
            new PlayerProgress(LevelProgress.START, Allegiance.START, Set.of(), null, Victims.NONE);

    /**
     * Create a progress that cannot change.
     */
    public PlayerProgress
    {
        rewards = Set.copyOf(rewards);
    }

    /**
     * Change the level.
     *
     * @param _level the new level
     * @return the new progress
     */
    public PlayerProgress withLevel(LevelProgress _level)
    {
        return new PlayerProgress(_level, allegiance, rewards, quests, victims);
    }

    /**
     * Change the nation, its kills or the right to choose.
     *
     * @param _allegiance the new allegiance
     * @return the new progress
     */
    public PlayerProgress withAllegiance(Allegiance _allegiance)
    {
        return new PlayerProgress(level, _allegiance, rewards, quests, victims);
    }

    /**
     * Mark the reward of a level as taken.
     *
     * @param _level the level
     * @return the new progress
     */
    public PlayerProgress withReward(int _level)
    {
        Set<Integer> taken = new HashSet<>(rewards);
        taken.add(_level);
        return new PlayerProgress(level, allegiance, taken, quests, victims);
    }

    /**
     * Change the quests of the day.
     *
     * @param _quests the new quests
     * @return the new progress
     */
    public PlayerProgress withQuests(DailyQuests _quests)
    {
        return new PlayerProgress(level, allegiance, rewards, _quests, victims);
    }

    /**
     * Change the players killed today.
     *
     * @param _victims the new victims
     * @return the new progress
     */
    public PlayerProgress withVictims(Victims _victims)
    {
        return new PlayerProgress(level, allegiance, rewards, quests, _victims);
    }
}
