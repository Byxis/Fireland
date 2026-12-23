package fr.byxis.fireland.core.session;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import java.net.InetAddress;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

class SessionListenerTest
{
    private final MemoryRepository m_repository = new MemoryRepository();
    private PlayerMock m_player;
    private SessionStore<Integer> m_store;
    private SessionListener m_listener;

    @BeforeEach
    void setUp()
    {
        ServerMock server = MockBukkit.mock();
        m_player = server.addPlayer();
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        Sessions sessions = new Sessions(server.getPluginManager()::callEvent, logger);
        m_store = sessions.add(m_repository);
        Messages messages = TestMessages.create();
        m_listener = new SessionListener(sessions, messages, logger);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private AsyncPlayerPreLoginEvent preLogin()
    {
        UUID uuid = m_player.getUniqueId();
        InetAddress address = InetAddress.getLoopbackAddress();
        return new AsyncPlayerPreLoginEvent(m_player.getName(), address, address, uuid, false,
                Bukkit.createProfile(uuid, m_player.getName()), "localhost", null);
    }

    @Test
    void loadsThePlayerBeforeTheyEnter()
    {
        AsyncPlayerPreLoginEvent event = preLogin();

        m_listener.onPreLogin(event);
        m_listener.onJoin(new PlayerJoinEvent(m_player, Component.empty()));

        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());
        assertTrue(m_store.find(m_player.getUniqueId()).isPresent());
        assertTrue(m_player.isOnline());
    }

    @Test
    void refusesAPlayerWhoseDataCannotBeLoaded()
    {
        m_repository.setBroken(true);
        AsyncPlayerPreLoginEvent event = preLogin();

        m_listener.onPreLogin(event);

        assertEquals(AsyncPlayerPreLoginEvent.Result.KICK_OTHER, event.getLoginResult());
        assertEquals("session.unavailable\n\nsession.unavailable",
                PlainTextComponentSerializer.plainText().serialize(event.kickMessage()));
    }

    @Test
    void doesNotLoadAPlayerAlreadyRefused()
    {
        AsyncPlayerPreLoginEvent event = preLogin();
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, Component.empty());

        m_listener.onPreLogin(event);

        assertTrue(m_store.find(m_player.getUniqueId()).isEmpty());
    }

    @Test
    void removesAPlayerWhoEntersWithoutData()
    {
        m_listener.onJoin(new PlayerJoinEvent(m_player, Component.empty()));

        assertFalse(m_player.isOnline());
    }

    @Test
    void savesAPlayerWhoLeaves() throws InterruptedException
    {
        m_listener.onPreLogin(preLogin());
        m_listener.onJoin(new PlayerJoinEvent(m_player, Component.empty()));
        m_store.update(m_player.getUniqueId(), value -> 4);

        m_listener.onQuit(new PlayerQuitEvent(m_player, Component.empty(), PlayerQuitEvent.QuitReason.DISCONNECTED));

        for (int i = 0; i < 100 && m_repository.row(m_player.getUniqueId()) == null; i++)
        {
            Thread.sleep(20);
        }
        assertNotNull(m_repository.row(m_player.getUniqueId()));
    }
}
