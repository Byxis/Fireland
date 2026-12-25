package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Optional;
import org.bukkit.Location;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class InterruptionTest
{
    private StaffModeServer m_server;
    private PlayerMock m_player;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_player = m_server.join("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void closesTheOpenMenu()
    {
        m_player.openInventory(m_server.get().createInventory(null, InventoryType.CHEST));
        assertEquals(InventoryType.CHEST, m_player.getOpenInventory().getType());

        assertEquals(Optional.empty(), new Interruption(List.of(), List.of()).stopAll(m_player));

        assertNotEquals(InventoryType.CHEST, m_player.getOpenInventory().getType());
    }

    @Test
    void givesTheExitOfThePlaceWhereThePlayerIs()
    {
        Location exit = m_server.respawn();
        Interruption interruption = new Interruption(List.of(),
                List.of(player -> Optional.empty(), player -> Optional.of(exit)));

        assertSame(exit, interruption.stopAll(m_player).orElseThrow());
    }
}
