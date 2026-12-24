package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.core.event.RecordingEventPublisher;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/**
 * A server with the shipped settings and no database, where every player arrives with healthy legs.
 */
final class InjuryFixture implements AutoCloseable
{
    static final InjurySettings SETTINGS = InjurySettings.from(YamlConfiguration.loadConfiguration(new InputStreamReader(
            InjuryFixture.class.getClassLoader().getResourceAsStream("injuries.yml"), StandardCharsets.UTF_8)));

    private final ServerMock m_server = MockBukkit.mock();
    private final Messages m_messages = TestMessages.create();
    private final RecordingEventPublisher m_events = new RecordingEventPublisher();
    private final Sessions m_sessions = new Sessions(m_events, Logger.getLogger("test"));
    private final SessionStore<Boolean> m_store = m_sessions.add(new HealthyLegs());
    private final Injuries m_injuries = new Injuries(m_store, m_events, m_messages);

    ServerMock server()
    {
        return m_server;
    }

    Messages messages()
    {
        return m_messages;
    }

    RecordingEventPublisher events()
    {
        return m_events;
    }

    Injuries injuries()
    {
        return m_injuries;
    }

    boolean isLegBroken(PlayerMock _player)
    {
        return m_injuries.isLegBroken(_player.getUniqueId());
    }

    ShakenPlayer join(String _name)
    {
        ShakenPlayer player = new ShakenPlayer(m_server, _name);
        m_server.addPlayer(player);
        SessionListener listener = new SessionListener(m_sessions, m_messages, Logger.getLogger("test"));
        InetAddress address = InetAddress.getLoopbackAddress();
        listener.onPreLogin(new AsyncPlayerPreLoginEvent(_name, address, address, player.getUniqueId(), false,
                m_server.createProfile(player.getUniqueId(), _name), "localhost", null));
        listener.onJoin(new PlayerJoinEvent(player, Component.empty()));
        return player;
    }

    static List<String> read(PlayerMock _player)
    {
        List<String> received = new ArrayList<>();
        for (Component text = _player.nextComponentMessage(); text != null; text = _player.nextComponentMessage())
        {
            received.add(PlainTextComponentSerializer.plainText().serialize(text).replaceFirst("^prefix", ""));
        }
        return received;
    }

    @Override
    public void close()
    {
        m_sessions.close();
        MockBukkit.unmock();
    }

    /**
     * The fake server cannot shake a screen, so this player counts the shakes.
     */
    static final class ShakenPlayer extends PlayerMock
    {
        private int m_shakes;

        private ShakenPlayer(ServerMock _server, String _name)
        {
            super(_server, _name);
        }

        int shakes()
        {
            return m_shakes;
        }

        @Override
        public void sendHurtAnimation(float _yaw)
        {
            m_shakes++;
        }
    }

    private static final class HealthyLegs implements PlayerDataRepository<Boolean>
    {
        @Override
        public Boolean load(UUID _uuid)
        {
            return false;
        }

        @Override
        public void save(UUID _uuid, Boolean _data)
        {
        }
    }
}
