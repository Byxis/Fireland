package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.event.world.WorldSaveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;

class WorldSaveListenerTest
{
    private final List<String> m_saves = new ArrayList<>();
    private final Sessions m_sessions = new Sessions(Logger.getAnonymousLogger());
    private ServerMock m_server;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_sessions.add(new SavedWithWorld()
        {
            @Override
            public void saveAll()
            {
                m_saves.add("everything");
            }

            @Override
            public void save(UUID _uuid)
            {
                m_saves.add("one player");
            }
        });
    }

    @AfterEach
    void tearDown()
    {
        m_sessions.close();
        MockBukkit.unmock();
    }

    @Test
    void savesThePlayersOnceForAllTheWorlds()
    {
        WorldSaveListener listener = new WorldSaveListener(m_sessions, () -> m_saves.add("inventories"));
        listener.onWorldSave(new WorldSaveEvent(m_server.addSimpleWorld("world")));
        listener.onWorldSave(new WorldSaveEvent(m_server.addSimpleWorld("bunker")));

        assertEquals(List.of("inventories", "everything"), m_saves);
    }

    @Test
    void savesAPlayerWhoLeaves()
    {
        m_sessions.leave(UUID.randomUUID());

        assertEquals(List.of("one player"), m_saves);
    }
}
