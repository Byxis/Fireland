package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class CaptureTest
{
    private static final int TOTAL = 300;
    private static final int WOLVES = 1;
    private static final int FOXES = 2;
    private static final Optional<Integer> NOBODY = Optional.empty();
    private static final UUID ANNA = new UUID(0, 1);
    private static final UUID BEN = new UUID(0, 2);
    private static final UUID CARL = new UUID(0, 3);
    private static final Map<Integer, Set<UUID>> EMPTY = Map.of();

    private Capture m_capture = new Capture(NOBODY, TOTAL);

    private void advance(int _seconds, Map<Integer, Set<UUID>> _inside, Map<Integer, Set<UUID>> _near,
            boolean _isOpen, Optional<Integer> _owner)
    {
        for (int second = 0; second < _seconds; second++)
        {
            m_capture.advance(_inside, _near, _isOpen, _owner, TOTAL);
        }
    }

    private void advance(int _seconds, Map<Integer, Set<UUID>> _inside, boolean _isOpen, Optional<Integer> _owner)
    {
        advance(_seconds, _inside, _inside, _isOpen, _owner);
    }

    private static Map<Integer, Set<UUID>> wolves(UUID... _players)
    {
        return Map.of(WOLVES, Arrays.stream(_players).collect(Collectors.toSet()));
    }

    private static Map<Integer, Set<UUID>> foxes(UUID... _players)
    {
        return Map.of(FOXES, Arrays.stream(_players).collect(Collectors.toSet()));
    }

    @Test
    void nothingStartsWhenTheCaptureIsClosed()
    {
        advance(10, wolves(ANNA), false, NOBODY);

        assertEquals(0, m_capture.points().seconds());
    }

    @Test
    void aPlayerWhoWaitsInTheCircleStartsWhenItOpens()
    {
        advance(10, wolves(ANNA), false, NOBODY);
        advance(10, wolves(ANNA), true, NOBODY);

        assertEquals(10, m_capture.points().seconds());
    }

    @Test
    void aCaptureGoesOnAfterTheEndWhileItsFactionIsThere()
    {
        advance(10, wolves(ANNA), true, NOBODY);
        advance(TOTAL - 10, wolves(ANNA), false, NOBODY);

        assertTrue(m_capture.points().isComplete(TOTAL));
    }

    @Test
    void aCaptureStopsAfterTheEndWhenItsFactionLeaves()
    {
        advance(100, wolves(ANNA), true, NOBODY);
        advance(1, EMPTY, false, NOBODY);
        assertEquals(0, m_capture.points().seconds());

        advance(10, wolves(ANNA), false, NOBODY);
        assertEquals(0, m_capture.points().seconds());
    }

    @Test
    void theOwnerGetsItsPointsBackWhenTheAttackStopsAfterTheEnd()
    {
        m_capture = new Capture(Optional.of(WOLVES), TOTAL);
        advance(50, foxes(ANNA), true, Optional.of(WOLVES));
        assertEquals(170, m_capture.points().seconds());

        advance(1, foxes(ANNA), false, Optional.of(WOLVES));
        assertEquals(168, m_capture.points().seconds());
        advance(1, EMPTY, false, Optional.of(WOLVES));
        assertEquals(CapturePoints.start(Optional.of(WOLVES), TOTAL), m_capture.points());
    }

    @Test
    void anotherFactionCannotStartAfterTheEnd()
    {
        advance(4, wolves(ANNA), true, NOBODY);
        Map<Integer, Set<UUID>> both = Map.of(WOLVES, Set.of(ANNA), FOXES, Set.of(BEN, CARL));
        advance(20, both, false, NOBODY);

        assertEquals(0, m_capture.points().seconds());
        advance(5, wolves(ANNA), false, NOBODY);
        assertEquals(new CapturePoints(Optional.of(WOLVES), 5), m_capture.points());
    }

    @Test
    void theOwnerIsCompleteAgainAfterTheProtection()
    {
        advance(20, wolves(ANNA), true, NOBODY);
        m_capture.restart(Optional.of(FOXES), TOTAL);

        assertEquals(90, m_capture.points().percent(TOTAL));
        assertEquals(Set.of(), m_capture.participants(WOLVES));
    }

    @Test
    void oneMinuteInTheCircleMakesAParticipant()
    {
        advance(200, wolves(ANNA), true, NOBODY);
        advance(59, wolves(ANNA, BEN), true, NOBODY);
        assertEquals(Set.of(ANNA), m_capture.participants(WOLVES));

        advance(1, wolves(ANNA, BEN), true, NOBODY);
        assertEquals(Set.of(ANNA, BEN), m_capture.participants(WOLVES));
    }

    @Test
    void halfOfTheCaptureNearTheZoneMakesAParticipant()
    {
        advance(151, wolves(ANNA), true, NOBODY);
        advance(148, wolves(ANNA), wolves(ANNA, BEN), true, NOBODY);
        assertEquals(Set.of(ANNA), m_capture.participants(WOLVES));

        advance(4, wolves(ANNA), wolves(ANNA, BEN), true, NOBODY);
        assertEquals(Set.of(ANNA, BEN), m_capture.participants(WOLVES));
    }

    @Test
    void aFactionThatLostEverythingStartsAgainWithoutItsParticipants()
    {
        advance(70, wolves(ANNA), true, NOBODY);
        advance(20, EMPTY, true, NOBODY);
        assertEquals(Set.of(ANNA), m_capture.participants(WOLVES));

        advance(20, EMPTY, true, NOBODY);
        assertEquals(Set.of(), m_capture.participants(WOLVES));
    }

    @Test
    void anotherDurationStartsTheCaptureAgain()
    {
        advance(200, wolves(ANNA), true, NOBODY);
        m_capture.advance(EMPTY, EMPTY, true, NOBODY, 60);
        assertEquals(new CapturePoints(NOBODY, 0), m_capture.points());
    }
}
