package fr.byxis.fireland.faction.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class CapturePointsTest
{
    private static final int TOTAL = 300;
    private static final int WOLVES = 1;
    private static final int FOXES = 2;
    private static final int BEARS = 3;
    private static final Optional<Integer> NOBODY = Optional.empty();

    private static CapturePoints points(int _faction, int _seconds)
    {
        return new CapturePoints(Optional.of(_faction), _seconds);
    }

    @Test
    void aCaptureAloneTakesTheTimeOfTheZoneWhateverTheNumberOfPlayers()
    {
        for (int players : new int[] {1, 6})
        {
            CapturePoints points = CapturePoints.start(NOBODY, TOTAL);
            for (int second = 1; second < TOTAL; second++)
            {
                points = points.advance(Map.of(WOLVES, players), NOBODY, TOTAL);
            }
            assertFalse(points.isComplete(TOTAL));

            points = points.advance(Map.of(WOLVES, players), NOBODY, TOTAL);
            assertTrue(points.isComplete(TOTAL));
            assertEquals(Optional.of(WOLVES), points.faction());
        }
    }

    @Test
    void theLargestFactionGoesUpWithAnOpponentInTheCircle()
    {
        assertEquals(points(WOLVES, 11), points(WOLVES, 10).advance(Map.of(WOLVES, 2, FOXES, 1), NOBODY, TOTAL));
    }

    @Test
    void thePointsOfAnotherFactionGoDownTwiceAsFast()
    {
        assertEquals(points(WOLVES, 8), points(WOLVES, 10).advance(Map.of(FOXES, 1), NOBODY, TOTAL));
    }

    @Test
    void thePointsOfTheLargestFactionStartAtZero()
    {
        CapturePoints empty = points(WOLVES, 1).advance(Map.of(FOXES, 1), NOBODY, TOTAL);

        assertEquals(new CapturePoints(NOBODY, 0), empty);
        assertEquals(points(FOXES, 1), empty.advance(Map.of(FOXES, 1), NOBODY, TOTAL));
    }

    @Test
    void nothingMovesWhenTheFirstPlaceIsShared()
    {
        CapturePoints points = points(WOLVES, 10);

        assertEquals(points, points.advance(Map.of(WOLVES, 2, FOXES, 2), NOBODY, TOTAL));
        assertEquals(points, points.advance(Map.of(WOLVES, 1, FOXES, 2, BEARS, 2), NOBODY, TOTAL));
        assertEquals(points, points.advance(Map.of(WOLVES, 1, FOXES, 1, BEARS, 1), NOBODY, TOTAL));
    }

    @Test
    void anEmptyCircleLosesThePointsOnlyWithoutOwner()
    {
        assertEquals(points(WOLVES, 8), points(WOLVES, 10).advance(Map.of(), NOBODY, TOTAL));
        assertEquals(points(WOLVES, 10), points(WOLVES, 10).advance(Map.of(), Optional.of(FOXES), TOTAL));
    }

    @Test
    void theOwnerStartsAndStaysAtNinety()
    {
        CapturePoints points = CapturePoints.start(Optional.of(WOLVES), TOTAL);

        assertEquals(90, points.percent(TOTAL));
        assertEquals(points, points.advance(Map.of(WOLVES, 3), Optional.of(WOLVES), TOTAL));
    }

    @Test
    void anAttackerBringsTheOwnerToZeroThenReachesOneHundred()
    {
        CapturePoints points = CapturePoints.start(Optional.of(WOLVES), TOTAL);
        int seconds = 0;
        while (!points.isComplete(TOTAL))
        {
            points = points.advance(Map.of(FOXES, 1), Optional.of(WOLVES), TOTAL);
            seconds++;
        }

        assertEquals(135 + TOTAL, seconds);
        assertEquals(Optional.of(FOXES), points.faction());
    }
}
