package fr.byxis.fireland.core.session;

import java.util.UUID;

/**
 * Read and write one kind of player data. Each module provides its own. Every method may block, because the sessions
 * only call them off the main thread.
 *
 * @param <T> the data of one player, which must be immutable and have an {@code equals} method, like a record
 */
public interface PlayerDataRepository<T>
{
    /**
     * Load the data of a player.
     *
     * @param _uuid the player
     * @return the stored data, or the starting data of a new player
     */
    T load(UUID _uuid);

    /**
     * Replace the stored data of a player.
     *
     * @param _uuid the player
     * @param _data the complete data to store
     */
    void save(UUID _uuid, T _data);
}
