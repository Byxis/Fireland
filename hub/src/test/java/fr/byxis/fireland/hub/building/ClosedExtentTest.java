package fr.byxis.fireland.hub.building;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.sk89q.worldedit.extent.NullExtent;
import com.sk89q.worldedit.math.BlockVector3;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ClosedExtentTest
{
    @Test
    void everyChangeIsRefusedAndToldOnce()
    {
        AtomicInteger told = new AtomicInteger();
        ClosedExtent extent = new ClosedExtent(new NullExtent(), told::incrementAndGet);
        assertEquals(0, told.get());

        assertFalse(extent.setBiome(BlockVector3.ZERO, null));
        assertFalse(extent.setBiome(BlockVector3.ONE, null));
        assertNull(extent.createEntity(null, null));

        assertEquals(1, told.get());
    }

    @Test
    void anEntityIsReadButNeverRemoved()
    {
        AtomicInteger told = new AtomicInteger();
        ClosedEntity entity = new ClosedEntity(null, () -> told.incrementAndGet() == 0);

        assertFalse(entity.remove());
        assertFalse(entity.setLocation(null));

        assertEquals(2, told.get());
    }
}
