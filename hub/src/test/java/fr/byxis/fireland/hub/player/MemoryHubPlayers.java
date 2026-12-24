package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.message.TestMessages;
import fr.byxis.fireland.core.persistence.RepositoryException;
import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.core.session.SessionListener;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.core.session.Sessions;
import java.net.InetAddress;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

/**
 * Keep the choices of the players in memory, with the sessions of the connected ones. This class contains no test.
 */
public class MemoryHubPlayers implements PlayerDataRepository<HubPlayer>
{
    private final Map<UUID, HubPlayer> m_rows = new ConcurrentHashMap<>();
    private final Sessions m_sessions = new Sessions(event -> m_rows.size(), Logger.getAnonymousLogger());
    private final SessionStore<HubPlayer> m_store = m_sessions.add(this);
    private volatile boolean m_isBroken;

    @Override
    public HubPlayer load(UUID _uuid)
    {
        return m_rows.getOrDefault(_uuid, HubPlayer.NEW);
    }

    @Override
    public void save(UUID _uuid, HubPlayer _data)
    {
        if (m_isBroken)
        {
            throw new RepositoryException("The database is broken", new IllegalStateException());
        }
        m_rows.put(_uuid, _data);
    }

    /**
     * Get the choices of the connected players.
     *
     * @return the store
     */
    public SessionStore<HubPlayer> store()
    {
        return m_store;
    }

    /**
     * Make every next save fail.
     */
    public void breakDown()
    {
        m_isBroken = true;
    }

    /**
     * Load a player, like the start of a connection does.
     *
     * @param _uuid the player
     * @param _name the name
     */
    public void connect(UUID _uuid, String _name)
    {
        InetAddress address = InetAddress.getLoopbackAddress();
        new SessionListener(m_sessions, TestMessages.create(), Logger.getAnonymousLogger()).onPreLogin(
                new AsyncPlayerPreLoginEvent(_name, address, address, _uuid, false, Bukkit.createProfile(_uuid, _name),
                        "localhost", null));
    }

    /**
     * Wait for the saves, then read what is stored. No player can be saved after this call.
     *
     * @param _uuid the player
     * @return the stored choices
     */
    public HubPlayer readSaved(UUID _uuid)
    {
        m_sessions.close();
        return load(_uuid);
    }
}
