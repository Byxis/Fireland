package fr.byxis.fireland.hub.player;

import fr.byxis.fireland.core.session.PlayerDataRepository;
import fr.byxis.fireland.core.session.SessionStore;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * Read and change the answers of a player, connected or not. A change is written before it counts, so nobody enters with
 * an answer that was not recorded. Every method may block, so call it off the main thread.
 */
public class HubPlayers
{
    private final PlayerDataRepository<HubPlayer> m_repository;
    private final SessionStore<HubPlayer> m_store;

    /**
     * Create the access.
     *
     * @param _repository the stored answers
     * @param _store      the answers of the players who are connected or connecting
     */
    public HubPlayers(PlayerDataRepository<HubPlayer> _repository, SessionStore<HubPlayer> _store)
    {
        this.m_repository = _repository;
        this.m_store = _store;
    }

    /**
     * Read the answers of a player.
     *
     * @param _player the player
     * @return the answers
     */
    public HubPlayer read(UUID _player)
    {
        return m_store.find(_player).orElseGet(() -> m_repository.load(_player));
    }

    /**
     * Change the answers of a player and write them.
     *
     * @param _player the player
     * @param _change gives the new answers from the current ones
     * @return the new answers
     */
    public HubPlayer change(UUID _player, UnaryOperator<HubPlayer> _change)
    {
        HubPlayer changed = _change.apply(read(_player));
        m_repository.save(_player, changed);
        if (m_store.find(_player).isPresent())
        {
            m_store.update(_player, _change);
        }
        return changed;
    }
}
