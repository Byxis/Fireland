package fr.byxis.fireland.world.stash;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.items.ItemCatalog;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.random.RandomGenerator;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;

class StashContentsTest
{
    private static final Find MARBLE = new Find("marble", 70, Map.of("marble", 2));
    private static final Find BONE = new Find("bone", 20, Map.of("bone", 1));
    private static final Find PISTOL = new Find("pistol", 10, Map.of("marble", 1, "missing_pistol", 1));

    private ItemCatalog m_items;

    @BeforeEach
    void setUp()
    {
        MockBukkit.mock();
        m_items = TestItems.catalog(Map.of("marble", Material.HEART_OF_THE_SEA, "bone", Material.BONE), "missing_pistol");
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private Map<String, Integer> drawEveryTicket(int _tickets, Find... _finds)
    {
        Map<String, Integer> found = new HashMap<>();
        for (int i = 0; i < _tickets; i++)
        {
            StashContents contents = new StashContents(List.of(_finds), m_items, new Ticket(i));
            found.merge(contents.draw().orElseThrow().find(), 1, Integer::sum);
        }
        return found;
    }

    @Test
    void respectsTheChances()
    {
        assertEquals(Map.of("marble", 70, "bone", 20), drawEveryTicket(90, MARBLE, BONE));
    }

    @Test
    void ignoresAFindThatCannotBeComplete()
    {
        assertEquals(Map.of("marble", 70, "bone", 20), drawEveryTicket(90, PISTOL, MARBLE, BONE));
    }

    @Test
    void givesTheAmountOfTheFile()
    {
        ItemStack marbles = new StashContents(List.of(MARBLE), m_items, new Ticket(0)).draw().orElseThrow().items().getFirst();

        assertEquals(Material.HEART_OF_THE_SEA, marbles.getType());
        assertEquals(2, marbles.getAmount());
    }

    @Test
    void isEmptyWhenNothingCanBeCreated()
    {
        assertEquals(Optional.empty(), new StashContents(List.of(PISTOL), m_items, new Ticket(0)).draw());
    }

    private record Ticket(int number) implements RandomGenerator
    {
        @Override
        public long nextLong()
        {
            return number;
        }

        @Override
        public int nextInt(int _bound)
        {
            return number;
        }
    }
}
