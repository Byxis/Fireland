package fr.byxis.fireland.hub.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.sk89q.jnbt.CompoundTag;
import com.sk89q.jnbt.StringTag;
import com.sk89q.jnbt.Tag;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EmptiedExtentTest
{
    private static CompoundTag dataWith(String... _names)
    {
        Map<String, Tag> data = new HashMap<>();
        for (String name : _names)
        {
            data.put(name, new StringTag(name));
        }
        return new CompoundTag(data);
    }

    @Test
    void aContainerKeepsItsNameButNothingToTake()
    {
        CompoundTag emptied = EmptiedExtent.empty(dataWith("Items", "LootTable", "RecipesUsed", "CustomName"), true);

        assertEquals(Set.of("CustomName"), emptied.getValue().keySet());
    }

    @Test
    void theItemsThatAreOnlyShownStay()
    {
        CompoundTag shelf = dataWith("Items", "last_interacted_slot");

        assertSame(shelf, EmptiedExtent.empty(shelf, false));
    }

    @Test
    void theHiddenItemOfAPotIsRemoved()
    {
        assertEquals(Set.of("sherds"), EmptiedExtent.empty(dataWith("item", "sherds"), false).getValue().keySet());
    }
}
