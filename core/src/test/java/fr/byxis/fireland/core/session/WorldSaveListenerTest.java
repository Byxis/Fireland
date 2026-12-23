package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.event.server.ServerTickEndEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.World;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.WorldSaveEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class WorldSaveListenerTest
{
    private final List<String> m_saves = new ArrayList<>();
    private final MemoryRepository m_repository = new MemoryRepository();
    private final Sessions m_sessions = new Sessions(event -> m_saves.add(event.getEventName()),
            Logger.getAnonymousLogger());
    private final SessionStore<Integer> m_store = m_sessions.add(m_repository);
    private final WorldSaveListener m_listener = new WorldSaveListener(m_sessions, this::saveServer);
    private boolean m_isBroken;
    private ServerMock m_server;
    private World m_world;

    @BeforeEach
    void setUp()
    {
        m_server = MockBukkit.mock();
        m_world = m_server.addSimpleWorld("world");
    }

    @AfterEach
    void tearDown()
    {
        m_sessions.close();
        MockBukkit.unmock();
    }

    private void saveServer()
    {
        m_saves.add("server");
        m_listener.onWorldSave(new WorldSaveEvent(m_world));
        if (m_isBroken)
        {
            throw new IllegalStateException("The disk is full");
        }
    }

    private UUID enter(String _name, int _value)
    {
        UUID uuid = m_server.addPlayer(_name).getUniqueId();
        m_sessions.load(uuid);
        m_sessions.join(uuid);
        m_store.update(uuid, value -> _value);
        return uuid;
    }

    private void quit(UUID _uuid)
    {
        m_listener.onQuit(new PlayerQuitEvent((PlayerMock) m_server.getPlayer(_uuid), Component.empty(),
                PlayerQuitEvent.QuitReason.DISCONNECTED));
    }

    private void endTick()
    {
        m_listener.onTickEnd(new ServerTickEndEvent(1, 1, 1));
    }

    @Test
    void savesEverythingOnceForAllTheWorlds()
    {
        m_listener.onWorldSave(new WorldSaveEvent(m_world));
        m_listener.onWorldSave(new WorldSaveEvent(m_server.addSimpleWorld("bunker")));

        assertEquals(List.of("server", "PlayerDataSaveEvent"), m_saves);
    }

    @Test
    void savesEverybodyWhenOnePlayerLeaves() throws InterruptedException
    {
        UUID payer = enter("Payer", 0);
        m_store.update(payer, value -> 3);
        UUID receiver = enter("Receiver", 7);

        quit(receiver);
        endTick();
        for (int i = 0; i < 100 && (m_store.countUnsaved() > 0 || m_store.find(receiver).isPresent()); i++)
        {
            Thread.sleep(20);
        }

        assertEquals(List.of("server", "PlayerDataSaveEvent"), m_saves);
        assertEquals(3, m_repository.row(payer));
        assertEquals(7, m_repository.row(receiver));
        assertTrue(m_store.find(receiver).isEmpty());
    }

    @Test
    void savesOnceForAllTheDeparturesOfATick()
    {
        quit(enter("Anna", 1));
        quit(enter("Boris", 2));
        assertEquals(List.of(), m_saves);

        endTick();
        endTick();
        assertEquals(List.of("server", "PlayerDataSaveEvent"), m_saves);
    }

    @Test
    void savesAgainAfterAFailure()
    {
        m_isBroken = true;
        assertThrows(IllegalStateException.class, () -> m_listener.onWorldSave(new WorldSaveEvent(m_world)));

        m_isBroken = false;
        m_listener.onWorldSave(new WorldSaveEvent(m_world));
        assertEquals(List.of("server", "server", "PlayerDataSaveEvent"), m_saves);
    }
}
