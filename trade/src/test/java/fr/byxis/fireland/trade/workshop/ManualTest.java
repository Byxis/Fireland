package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ManualTest
{
    @Test
    void addsOneTwoAndThreePlaces()
    {
        assertEquals(6, Workbench.EMPTY.read(Manual.APPRENTICE).read(Manual.ARTISAN).read(Manual.EXPERT).manualSlots());
        assertEquals(1, Workbench.EMPTY.read(Manual.APPRENTICE).read(Manual.APPRENTICE).manualSlots());
    }

    @Test
    void isFoundByItsItem()
    {
        assertEquals(Optional.of(Manual.ARTISAN), Manual.of("manual_artisan"));
        assertEquals(Optional.empty(), Manual.of("scrap"));
    }
}
