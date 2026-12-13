package fr.byxis.fireland.core.player;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.destroystokyo.paper.profile.PlayerProfile;
import fr.byxis.fireland.core.persistence.CoreSchema;
import fr.byxis.fireland.core.persistence.Database;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.core.persistence.TestDatabase;
import java.lang.reflect.Proxy;
import java.net.InetAddress;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PlayerDirectoryListenerTest
{
    private static final UUID PLAYER = UUID.fromString("00000000-0000-0000-0000-000000000001");

    private final List<LogRecord> m_logs = new ArrayList<>();
    private Database m_database;
    private PlayerDirectory m_directory;
    private PlayerDirectoryListener m_listener;

    @BeforeEach
    void setUp() throws SQLException
    {
        Logger logger = Logger.getAnonymousLogger();
        logger.setUseParentHandlers(false);
        logger.addHandler(new LogCollector());
        m_database = TestDatabase.create();
        CoreSchema.migrate(new MigrationRunner(m_database, Logger.getLogger("test")));
        m_directory = new PlayerDirectory(new PlayerRepository(m_database));
        m_listener = new PlayerDirectoryListener(m_directory, logger);
    }

    @AfterEach
    void tearDown()
    {
        m_database.close();
    }

    private final class LogCollector extends Handler
    {
        @Override
        public void publish(LogRecord _record)
        {
            m_logs.add(_record);
        }

        @Override
        public void flush()
        {
        }

        @Override
        public void close()
        {
        }
    }

    private static AsyncPlayerPreLoginEvent createEvent()
    {
        PlayerProfile profile = (PlayerProfile) Proxy.newProxyInstance(PlayerProfile.class.getClassLoader(),
                new Class<?>[] {PlayerProfile.class}, (proxy, method, arguments) -> switch (method.getName())
                {
                    case "getId" -> PLAYER;
                    case "getName" -> "Survivor";
                    default -> null;
                });
        InetAddress address = InetAddress.getLoopbackAddress();
        return new AsyncPlayerPreLoginEvent("Survivor", address, address, PLAYER, false, profile, "localhost", null);
    }

    @Test
    void storesAPlayerWhoJoins()
    {
        m_listener.onPreLogin(createEvent());

        assertEquals(PLAYER, m_directory.findByName("Survivor").orElseThrow().uuid());
    }

    @Test
    void ignoresAPlayerWhoIsRefused()
    {
        AsyncPlayerPreLoginEvent event = createEvent();
        event.disallow(AsyncPlayerPreLoginEvent.Result.KICK_BANNED, Component.empty());

        m_listener.onPreLogin(event);

        assertTrue(m_directory.all().isEmpty());
    }

    @Test
    void letsThePlayerInAndLogsTheErrorWhenTheDatabaseFails()
    {
        m_database.close();
        AsyncPlayerPreLoginEvent event = createEvent();

        assertDoesNotThrow(() -> m_listener.onPreLogin(event));

        assertEquals(AsyncPlayerPreLoginEvent.Result.ALLOWED, event.getLoginResult());
        assertEquals(List.of(Level.SEVERE), m_logs.stream().map(LogRecord::getLevel).toList());
    }
}
