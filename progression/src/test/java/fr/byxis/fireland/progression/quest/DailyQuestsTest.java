package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class DailyQuestsTest
{
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private static DailyQuests quests(int _finished)
    {
        List<QuestProgress> quests = IntStream.range(0, DailyQuests.COUNT)
                .mapToObj(i -> new QuestProgress("quest-" + i, 0, Set.of(), i < _finished))
                .collect(Collectors.toList());
        return new DailyQuests(TODAY, quests, false);
    }

    @Test
    void theBonusIsReadyWhenTheFourQuestsAreFinished()
    {
        assertFalse(quests(3).isBonusReady());
        assertTrue(quests(4).isBonusReady());
    }

    @Test
    void theBonusIsTakenOnce()
    {
        DailyQuests taken = quests(4).takeBonus();

        assertTrue(taken.isBonusTaken());
        assertFalse(taken.isBonusReady());
        assertThrows(IllegalStateException.class, taken::takeBonus);
    }

    @Test
    void replacesTheProgressOfOneQuest()
    {
        DailyQuests changed = quests(0).with(new QuestProgress("quest-2", 7, Set.of(), false));

        assertEquals(List.of(0, 0, 7, 0), changed.quests().stream().map(QuestProgress::amount).toList());
    }
}
