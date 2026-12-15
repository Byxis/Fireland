package fr.byxis.fireland.progression.quest;

import java.time.LocalDate;
import java.util.List;

/**
 * The quests of a player for one day.
 *
 * @param date         the day
 * @param quests       the quests, always {@link #COUNT}
 * @param isBonusTaken whether the reward of the whole day was given
 */
public record DailyQuests(LocalDate date, List<QuestProgress> quests, boolean isBonusTaken)
{
    /** How many quests a day has. */
    public static final int COUNT = 4;

    /**
     * Create quests that cannot change.
     */
    public DailyQuests
    {
        quests = List.copyOf(quests);
        if (quests.size() != COUNT)
        {
            throw new IllegalArgumentException("A day has " + COUNT + " quests, not " + quests.size());
        }
    }

    /**
     * Tell if the reward of the whole day can be given.
     *
     * @return whether every quest is finished and the reward was not given
     */
    public boolean isBonusReady()
    {
        return !isBonusTaken && quests.stream().allMatch(QuestProgress::isFinished);
    }

    /**
     * Mark the reward of the whole day as given.
     *
     * @return the new quests
     * @throws IllegalStateException if the reward cannot be given
     */
    public DailyQuests takeBonus()
    {
        if (!isBonusReady())
        {
            throw new IllegalStateException("The bonus of the day " + date + " is not ready");
        }
        return new DailyQuests(date, quests, true);
    }

    /**
     * Replace the progress of one quest.
     *
     * @param _progress the new progress
     * @return the new quests
     */
    public DailyQuests with(QuestProgress _progress)
    {
        return new DailyQuests(date, quests.stream()
                .map(current -> current.quest().equals(_progress.quest()) ? _progress : current)
                .toList(), isBonusTaken);
    }
}
