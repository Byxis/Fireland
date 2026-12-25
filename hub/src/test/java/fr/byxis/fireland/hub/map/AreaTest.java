package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class AreaTest
{
    private static final Area AREA = new Area(-10, 0, 20, 15);

    @Test
    void countsBothLimits()
    {
        assertEquals(31, AREA.width());
        assertEquals(16, AREA.length());
        assertTrue(AREA.contains(-10, 0));
        assertTrue(AREA.contains(20, 15));
        assertFalse(AREA.contains(21, 15));
        assertFalse(AREA.contains(20, 16));
        assertFalse(AREA.contains(-11, 0));
        assertFalse(AREA.contains(-10, -1));
    }

    @Test
    void overlapsAnAreaThatTouchesOneBlock()
    {
        assertTrue(AREA.overlaps(new Area(20, 15, 40, 40)));
        assertTrue(AREA.overlaps(new Area(0, 5, 1, 6)));
        assertFalse(AREA.overlaps(new Area(21, 0, 40, 15)));
        assertFalse(AREA.overlaps(new Area(-10, 16, 20, 30)));
    }

    @Test
    void growsOnEachSide()
    {
        assertEquals(new Area(-26, -16, 36, 31), AREA.grow(16));
    }

    @Test
    void cutsAlongTheChunks()
    {
        assertEquals(List.of(new Area(-10, 0, -1, 15), new Area(0, 0, 15, 15), new Area(16, 0, 20, 15)), AREA.cutByChunk());
        assertEquals(List.of(new Area(3, 3, 4, 4)), new Area(3, 3, 4, 4).cutByChunk());
    }

    @Test
    void refusesCornersInTheWrongOrder()
    {
        assertThrows(IllegalArgumentException.class, () -> new Area(1, 0, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Area(0, 1, 0, 0));
    }
}
