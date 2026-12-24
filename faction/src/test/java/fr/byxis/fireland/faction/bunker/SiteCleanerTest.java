package fr.byxis.fireland.faction.bunker;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.BoundingBox;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class SiteCleanerTest
{
    private static final BoundingBox SITE = new BoundingBox(-40, 0, -40, 40, 60, 40);

    private World m_world;
    private Entity m_player;
    private Entity m_stand;
    private Entity m_item;
    private Entity m_neighbour;

    @BeforeEach
    void start()
    {
        ServerMock server = MockBukkit.mock();
        m_world = server.addSimpleWorld("bunker");
        m_player = server.addPlayer();
        m_player.teleport(new Location(m_world, 5, 10, 5));
        m_stand = m_world.spawn(new Location(m_world, -20, 10, 30), ArmorStand.class);
        m_item = m_world.dropItem(new Location(m_world, 20, 10, -30), ItemStack.of(Material.DIAMOND));
        m_neighbour = m_world.spawn(new Location(m_world, 41, 10, 5), ArmorStand.class);
    }

    @AfterEach
    void stop()
    {
        MockBukkit.unmock();
    }

    private List<Boolean> areStillThere()
    {
        return List.of(m_player, m_stand, m_item, m_neighbour).stream().map(Entity::isValid).toList();
    }

    @Test
    void removesTheDecorationBeforeItIsPastedAgain()
    {
        SiteCleaner.removeDecoration(m_world, SITE);

        assertEquals(List.of(true, false, true, true), areStillThere());
    }

    @Test
    void leavesNothingToTheNextFaction()
    {
        SiteCleaner.removeEverything(m_world, SITE);

        assertEquals(List.of(true, false, false, true), areStillThere());
    }
}
