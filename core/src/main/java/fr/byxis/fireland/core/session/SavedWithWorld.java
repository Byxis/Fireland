package fr.byxis.fireland.core.session;

import java.util.UUID;

/**
 * Data saved at the same moment as the world and the inventories, so a crash brings everything back to the same moment.
 * Both methods run on the main thread. They must read the data before they return, and write it later.
 */
public interface SavedWithWorld
{
    /**
     * Save everything that changed.
     */
    void saveAll();

    /**
     * Save what belongs to a player who leaves.
     *
     * @param _uuid the player
     */
    void save(UUID _uuid);
}
