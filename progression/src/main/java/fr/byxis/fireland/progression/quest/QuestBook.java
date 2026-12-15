package fr.byxis.fireland.progression.quest;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.random.RandomGenerator;
import java.util.stream.Stream;

/**
 * Every quest, and the choice of the ones of a day. A quest in several parts is drawn by its first part. Its other
 * parts come the next days, and a part that is not finished comes back with its progress.
 */
public final class QuestBook
{
    private final Map<String, Quest> m_quests;
    private final Map<String, String> m_firstParts = new HashMap<>();

    /**
     * Create the book.
     *
     * @param _quests the quests, by their name
     * @throws IllegalArgumentException if the parts of a quest do not follow each other, or if there are not enough
     *                                  quests for one day
     */
    public QuestBook(Map<String, Quest> _quests)
    {
        this.m_quests = new TreeMap<>(_quests);
        List<String> following = m_quests.values().stream().map(Quest::next).filter(next -> next != null).toList();
        m_quests.keySet().stream().filter(id -> !following.contains(id)).forEach(this::follow);
        for (String id : m_quests.keySet())
        {
            require(m_firstParts.containsKey(id), id + " is in parts that turn in a circle");
        }
        require(firstParts().count() >= DailyQuests.COUNT, "A day needs " + DailyQuests.COUNT + " different quests");
    }

    /**
     * Get the name of every quest.
     *
     * @return the names, in alphabetical order
     */
    public Set<String> ids()
    {
        return Collections.unmodifiableSet(m_quests.keySet());
    }

    /**
     * Get a quest.
     *
     * @param _id its name
     * @return the quest
     * @throws IllegalArgumentException if it does not exist
     */
    public Quest get(String _id)
    {
        Quest quest = m_quests.get(_id);
        require(quest != null, "The quest " + _id + " does not exist");
        return quest;
    }

    /**
     * Choose the quests of a player who never had any.
     *
     * @param _today  the day
     * @param _random the source of the draw
     * @return the quests
     */
    public DailyQuests firstDay(LocalDate _today, RandomGenerator _random)
    {
        return complete(_today, List.of(), false, _random);
    }

    /**
     * Choose the quests that replace the ones of an older day.
     *
     * @param _previous the older quests
     * @param _today    the day
     * @param _random   the source of the draw
     * @return the quests
     */
    public DailyQuests nextDay(DailyQuests _previous, LocalDate _today, RandomGenerator _random)
    {
        List<QuestProgress> kept = _previous.quests().stream().flatMap(progress -> continued(progress).stream()).toList();
        return complete(_today, kept, false, _random);
    }

    /**
     * Replace the quests that are not in the file any more.
     *
     * @param _quests the quests of a player
     * @param _random the source of the draw
     * @return the same quests if they all exist
     */
    public DailyQuests repair(DailyQuests _quests, RandomGenerator _random)
    {
        List<QuestProgress> kept = _quests.quests().stream()
                .filter(progress -> m_quests.containsKey(progress.quest()))
                .toList();
        return complete(_quests.date(), kept, _quests.isBonusTaken(), _random);
    }

    private Optional<QuestProgress> continued(QuestProgress _progress)
    {
        Quest quest = m_quests.get(_progress.quest());
        if (quest == null || !isInParts(quest))
        {
            return Optional.empty();
        }
        return _progress.isFinished() ? Optional.ofNullable(quest.next()).map(QuestProgress::start)
                : Optional.of(_progress);
    }

    private DailyQuests complete(LocalDate _date, List<QuestProgress> _kept, boolean _isBonusTaken,
            RandomGenerator _random)
    {
        List<String> used = _kept.stream().map(progress -> m_firstParts.get(progress.quest())).toList();
        List<String> available = new ArrayList<>(firstParts().filter(id -> !used.contains(id)).toList());
        List<QuestProgress> quests = new ArrayList<>(_kept);
        while (quests.size() < DailyQuests.COUNT)
        {
            quests.add(QuestProgress.start(available.remove(_random.nextInt(available.size()))));
        }
        return new DailyQuests(_date, quests, _isBonusTaken);
    }

    private boolean isInParts(Quest _quest)
    {
        return _quest.next() != null || !m_firstParts.get(_quest.id()).equals(_quest.id());
    }

    private Stream<String> firstParts()
    {
        return m_quests.keySet().stream().filter(id -> id.equals(m_firstParts.get(id)));
    }

    private void follow(String _first)
    {
        String part = _first;
        while (part != null)
        {
            require(m_quests.containsKey(part), "A part of " + _first + " leads to " + part + ", which does not exist");
            require(m_firstParts.put(part, _first) == null, part + " follows two different quests");
            part = m_quests.get(part).next();
        }
    }

    private static void require(boolean _valid, String _problem)
    {
        if (!_valid)
        {
            throw new IllegalArgumentException(_problem);
        }
    }
}
