package fr.byxis.fireland.hub.moderation;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.List;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WatchBarTest
{
    private StaffModeServer m_server;
    private Watches m_watches;
    private WatchBar m_bar;
    private PlayerMock m_anna;

    @BeforeEach
    void setUp()
    {
        m_server = new StaffModeServer();
        m_watches = m_server.watches(true);
        m_bar = new WatchBar(m_watches, player -> TestStates.of(player, true), TestMessages.create());
        m_anna = m_server.joinStaff("Anna");
        m_server.mode().enter(m_anna);
    }

    @AfterEach
    void tearDown()
    {
        m_server.close();
    }

    private String read()
    {
        m_bar.run(List.of(m_anna));
        return PlainTextComponentSerializer.plainText().serialize(m_anna.nextActionBar());
    }

    @Test
    void remindsOfTheMode()
    {
        assertEquals("staff.bar.mode", read());
    }

    @Test
    void describesTheWatchedPlayerUntilTheyLeave()
    {
        PlayerMock ben = m_server.join("Ben");
        m_watches.start(m_anna, ben);
        assertEquals("staff.bar.watching", read());

        ben.disconnect();
        assertEquals("staff.bar.mode", read());
    }
}
