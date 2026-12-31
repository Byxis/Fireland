package fr.byxis.fireland.trade.workshop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class RepairPriceTest
{
    @Test
    void asksAQuarterOfTheCraftForACompletelyWornWeapon()
    {
        assertEquals(38, RepairPrice.of(150, 100, 100));
    }

    @Test
    void followsTheWearRoundedUp()
    {
        assertEquals(15, RepairPrice.of(145, 40, 100));
        assertEquals(1, RepairPrice.of(145, 1, 1000));
    }

    @Test
    void asksNothingWithoutWear()
    {
        assertEquals(0, RepairPrice.of(145, 0, 100));
    }

    @Test
    void refusesAWeaponThatCannotWear()
    {
        assertThrows(IllegalArgumentException.class, () -> RepairPrice.of(145, 1, 0));
    }
}
