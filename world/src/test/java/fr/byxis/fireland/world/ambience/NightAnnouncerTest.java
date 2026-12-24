package fr.byxis.fireland.world.ambience;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import fr.byxis.fireland.core.message.TestMessages;
import java.util.Set;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.kyori.adventure.title.Title;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class NightAnnouncerTest
{
    private ServerMock m_server;
    private TitleReader m_player;
    private NightAnnouncer m_announcer;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_player = new TitleReader(m_server);
        m_server.addPlayer(m_player);
        m_announcer = new NightAnnouncer(Set.of(m_player.getWorld().getName()), TestMessages.create());
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private String announced(Sky _sky)
    {
        m_player.m_seen = null;
        m_announcer.run(_sky, m_server.getOnlinePlayers());
        return m_player.m_seen;
    }

    @ParameterizedTest
    @EnumSource(Sky.class)
    void theStartOfTheServerAnnouncesNothing(Sky _sky)
    {
        assertNull(announced(_sky));
        assertNull(announced(_sky));
    }

    @Test
    void announcesEachChangeOnce()
    {
        announced(Sky.DAY);

        assertEquals("night.nightfall", announced(Sky.NIGHT));
        assertNull(announced(Sky.NIGHT));
        assertEquals("night.sunrise", announced(Sky.DAY));
        assertNull(announced(Sky.DAY));
    }

    @Test
    void theSunriseFollowsABloodMoonToo()
    {
        announced(Sky.DAY);

        assertEquals("night.blood-moon", announced(Sky.BLOOD_MOON));
        assertEquals("night.sunrise", announced(Sky.DAY));
    }

    @Test
    void anotherNightIsNotANightfall()
    {
        announced(Sky.NIGHT);

        assertNull(announced(Sky.BLOOD_MOON));
    }

    @Test
    void thePlayersOfTheOtherWorldsAreNotTold()
    {
        m_player.teleport(m_server.addSimpleWorld("essaim").getSpawnLocation());
        announced(Sky.DAY);

        assertNull(announced(Sky.NIGHT));
    }

    private static final class TitleReader extends PlayerMock
    {
        private String m_seen;

        private TitleReader(ServerMock _server)
        {
            super(_server, "Anna");
        }

        @Override
        public void showTitle(Title _title)
        {
            m_seen = PlainTextComponentSerializer.plainText().serialize(_title.subtitle());
        }
    }
}
