package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.junit.jupiter.api.Test;

class SiteGroundTest
{
    private static final int CHUNKS = 121;

    @Test
    void loadsTheChunksAroundTheEntrance()
    {
        Set<List<Integer>> loaded = new HashSet<>();

        SiteGround.load(new Location(null, 451.5, 14, -1.5), (x, z) -> loaded.add(List.of(x, z)));

        assertEquals(CHUNKS, loaded.size());
        assertTrue(loaded.contains(List.of(23, -6)));
        assertTrue(loaded.contains(List.of(33, 4)));
        assertFalse(loaded.contains(List.of(34, 4)));
    }
}
