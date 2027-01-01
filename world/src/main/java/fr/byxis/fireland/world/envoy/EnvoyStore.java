package fr.byxis.fireland.world.envoy;

import java.util.Optional;

/**
 * Where the drop is kept between two starts.
 */
interface EnvoyStore
{
    Optional<SavedDrop> find();

    void replace(Optional<SavedDrop> _drop);
}
