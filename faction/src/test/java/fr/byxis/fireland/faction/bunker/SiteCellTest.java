package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SiteCellTest
{
    @Test
    void eachBlockIsInOneCell()
    {
        Set<List<Integer>> blocks = new HashSet<>();

        for (SiteCell cell : SiteCell.cut(17, 5, 8))
        {
            for (int x = cell.x(); x < cell.x() + cell.width(); x++)
            {
                for (int y = cell.y(); y < cell.y() + cell.height(); y++)
                {
                    for (int z = cell.z(); z < cell.z() + cell.length(); z++)
                    {
                        assertTrue(blocks.add(List.of(x, y, z)));
                    }
                }
            }
        }

        assertEquals(17 * 5 * 8, blocks.size());
        assertTrue(blocks.contains(List.of(16, 4, 7)));
    }
}
