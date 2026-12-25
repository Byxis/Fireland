package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.util.List;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class StaffTraceTest
{
    private StaffModeServer m_server;
    private TestTrace m_trace;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_trace = m_server.trace();
        m_anna = m_server.joinStaff("Anna");
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    @Test
    void recordsTheLengthOfAVisit()
    {
        m_server.mode().enter(m_anna);
        m_trace.wait(Duration.ofMinutes(2));
        m_server.mode().leave(m_anna);

        assertEquals(List.of("STAFF_ENTERED", "STAFF_LEFT 120"), m_trace.read());
    }

    @Test
    void recordsAnEntranceDuringACombat()
    {
        m_trace.fight(m_anna);

        m_server.mode().enter(m_anna);

        assertEquals(List.of("STAFF_ENTERED IN_COMBAT"), m_trace.read());
    }

    @Test
    void aDisconnectionAndAStopEndTheVisitOnce()
    {
        m_server.mode().enter(m_anna);
        m_anna.disconnect();
        m_anna.reconnect();

        m_server.mode().enter(m_anna);
        m_server.mode().quitAll();

        assertEquals(List.of("STAFF_ENTERED", "STAFF_LEFT 0", "STAFF_ENTERED", "STAFF_LEFT 0"), m_trace.read());
    }

    @Test
    void recordsAWatchedPlayerOnce()
    {
        PlayerMock ben = m_server.join("Ben");
        PlayerMock carl = m_server.join("Carl");
        Watches watches = m_server.watches(true);
        m_server.mode().enter(m_anna);

        watches.start(m_anna, ben);
        watches.remember(m_anna, ben);
        watches.remember(m_anna, carl);

        assertEquals(List.of("STAFF_ENTERED", "STAFF_WATCHED Ben", "STAFF_WATCHED Carl"), m_trace.read());
    }

    @Test
    void namesTheItems()
    {
        m_trace.get().move(StaffFactType.STAFF_TOOK, m_anna, "Ben", ItemStack.of(Material.DIAMOND), 3);
        m_trace.get().move(StaffFactType.STAFF_GAVE, m_anna, "Ben", ItemStack.of(Material.EMERALD), 1);

        assertEquals(List.of("STAFF_TOOK Ben: GEM 3", "STAFF_GAVE Ben: emerald 1"), m_trace.read());
    }
}
