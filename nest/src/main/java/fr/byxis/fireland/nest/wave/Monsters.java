package fr.byxis.fireland.nest.wave;

import io.papermc.paper.math.FinePosition;
import java.util.Optional;
import java.util.UUID;

/**
 * The monsters of the world of the nests. The game gives MythicMobs, and the tests give a list.
 */
public interface Monsters
{
    /**
     * Make a monster appear.
     *
     * @param _type its name
     * @param _at   where
     * @return the monster, or empty if it could not appear
     */
    Optional<UUID> spawn(String _type, FinePosition _at);

    /**
     * Remove a monster without killing it, so it drops nothing.
     *
     * @param _monster the monster
     */
    void remove(UUID _monster);
}
