package fr.byxis.fireland.progression.quest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class QuestBookTest
{
    private static final LocalDate MONDAY = LocalDate.of(2026, 12, 14);
    private static final LocalDate TUESDAY = MONDAY.plusDays(1);
    private static final int DRAWS = 200;

    private final Random m_random = new Random(1);

    private static Quest quest(String _id, String _next)
    {
        return new Quest(_id, new CraftObjective(5), 100, 0, _next);
    }

    private static QuestBook book(Quest... _quests)
    {
        return new QuestBook(Stream.of(_quests).collect(Collectors.toMap(Quest::id, Function.identity())));
    }

    private static QuestBook sevenQuests()
    {
        return book(quest("a", null), quest("b", null), quest("c", null), quest("d", null), quest("e", null),
                quest("radio-1", "radio-2"), quest("radio-2", null));
    }

    private static DailyQuests monday(QuestProgress... _quests)
    {
        return new DailyQuests(MONDAY, List.of(_quests), false);
    }

    private static QuestProgress finished(String _id)
    {
        return new QuestProgress(_id, 5, Set.of(), true);
    }

    private static Set<String> ids(DailyQuests _quests)
    {
        return _quests.quests().stream().map(QuestProgress::quest).collect(Collectors.toSet());
    }

    @Test
    void givesFourDifferentQuests()
    {
        for (int i = 0; i < DRAWS; i++)
        {
            DailyQuests first = sevenQuests().firstDay(MONDAY, m_random);

            assertEquals(MONDAY, first.date());
            assertEquals(DailyQuests.COUNT, ids(first).size());
            assertFalse(first.isBonusTaken());
        }
    }

    @Test
    void everyQuestCanComeOutExceptTheFollowingParts()
    {
        Set<String> drawn = new HashSet<>();
        for (int i = 0; i < DRAWS; i++)
        {
            drawn.addAll(ids(sevenQuests().firstDay(MONDAY, m_random)));
        }

        assertEquals(Set.of("a", "b", "c", "d", "e", "radio-1"), drawn);
    }

    @Test
    void theNextPartReplacesAFinishedPart()
    {
        DailyQuests next = sevenQuests().nextDay(
                monday(finished("radio-1"), finished("a"), finished("b"), finished("c")), TUESDAY, m_random);

        assertEquals(TUESDAY, next.date());
        assertTrue(next.quests().contains(QuestProgress.start("radio-2")));
        assertFalse(ids(next).contains("radio-1"));
        assertEquals(DailyQuests.COUNT, ids(next).size());
    }

    @Test
    void aPartThatIsNotFinishedKeepsItsProgress()
    {
        QuestProgress started = new QuestProgress("radio-2", 3, Set.of(), false);

        DailyQuests next = sevenQuests().nextDay(
                monday(started, finished("a"), finished("b"), finished("c")), TUESDAY, m_random);

        assertTrue(next.quests().contains(started));
        assertFalse(ids(next).contains("radio-1"));
    }

    @Test
    void aSingleQuestThatIsNotFinishedStartsAgain()
    {
        DailyQuests next = sevenQuests().nextDay(monday(new QuestProgress("a", 3, Set.of(), false), finished("b"),
                finished("c"), finished("d")), TUESDAY, m_random);

        assertTrue(next.quests().stream().allMatch(quest -> quest.amount() == 0));
    }

    @Test
    void replacesAQuestThatLeftTheFile()
    {
        DailyQuests repaired = sevenQuests().repair(
                monday(finished("gone"), finished("a"), finished("b"), finished("c")), m_random);

        assertEquals(MONDAY, repaired.date());
        assertEquals(DailyQuests.COUNT, ids(repaired).size());
        assertTrue(repaired.quests().contains(finished("a")));
        assertFalse(ids(repaired).contains("gone"));
    }

    @Test
    void refusesAQuestThatLeadsNowhere()
    {
        assertMistake("a", quest("a", "z"), quest("b", null), quest("c", null), quest("d", null));
    }

    @Test
    void refusesTwoQuestsWithTheSameNextPart()
    {
        assertMistake("e", quest("a", "e"), quest("b", "e"), quest("c", null), quest("d", null), quest("e", null));
    }

    @Test
    void refusesPartsThatLoop()
    {
        assertMistake("loop", quest("a", null), quest("b", null), quest("c", null), quest("d", null),
                quest("loop-1", "loop-2"), quest("loop-2", "loop-1"));
    }

    @Test
    void refusesABookTooSmallForOneDay()
    {
        assertThrows(IllegalArgumentException.class, () -> book(quest("a", null), quest("b", null), quest("c", null)));
    }

    private static void assertMistake(String _expected, Quest... _quests)
    {
        Exception error = assertThrows(IllegalArgumentException.class, () -> book(_quests));

        assertTrue(error.getMessage().contains(_expected), error.getMessage());
    }

    @Test
    void anUnknownQuestIsAMistakeOfTheCode()
    {
        assertThrows(IllegalArgumentException.class, () -> sevenQuests().get("z"));
        assertEquals(quest("a", null), sevenQuests().get("a"));
    }
}
