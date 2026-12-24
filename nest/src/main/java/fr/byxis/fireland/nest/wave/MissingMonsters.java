package fr.byxis.fireland.nest.wave;

import io.papermc.paper.math.FinePosition;
import java.util.Optional;
import java.util.UUID;

/**
 * The monsters of a server without MythicMobs: none appears, so each wave ends at once.
 */
public class MissingMonsters implements Monsters
{
    @Override
    public Optional<UUID> spawn(String _type, FinePosition _at)
    {
        return Optional.empty();
    }

    @Override
    public void remove(UUID _monster)
    {
        throw new IllegalStateException("No monster can appear without MythicMobs");
    }
}
