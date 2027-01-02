package fr.byxis.fireland.hub.profile;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class SurvivorTest
{
    private static Survivor survivor(String _name, boolean _isOnline, long _bounty)
    {
        return new Survivor(UUID.randomUUID(), _name, _isOnline, _bounty, Optional.empty());
    }

    @Test
    void theAbsentComeLastAndTheWantedFirstOnEachSide()
    {
        List<String> names = Stream.of(survivor("zoe", true, 0), survivor("Away", false, 0), survivor("bob", true, 10),
                        survivor("Runaway", false, 900),
                        survivor("Carl", true, 500), survivor("anna", true, 0))
                .sorted(Survivor.LIST_ORDER)
                .map(Survivor::name)
                .toList();

        assertEquals(List.of("Carl", "bob", "anna", "zoe", "Runaway", "Away"), names);
    }

    @Test
    void aSurvivorWithABountyIsHunted()
    {
        assertTrue(survivor("Anna", true, 1).isHunted());
        assertTrue(survivor("Anna", false, 1).isHunted());
        assertFalse(survivor("Anna", true, 0).isHunted());
    }
}
