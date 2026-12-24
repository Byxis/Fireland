package fr.byxis.fireland.hub.staff;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class StackMergerTest
{
    @Test
    void fillsTheFirstStacks()
    {
        assertEquals(List.of(4, 2, 0), StackMerger.merge(List.of(1, 2, 3), 4));
        assertEquals(List.of(64, 0), StackMerger.merge(List.of(40, 24), 64));
    }

    @Test
    void doesNotChangeWhatIsFull()
    {
        assertEquals(List.of(4, 4, 1), StackMerger.merge(List.of(4, 4, 1), 4));
        assertEquals(List.of(1, 1), StackMerger.merge(List.of(1, 1), 1));
    }

    @Test
    void leavesAStackThatIsTooBig()
    {
        assertEquals(List.of(64, 4, 0), StackMerger.merge(List.of(64, 1, 3), 4));
    }
}
