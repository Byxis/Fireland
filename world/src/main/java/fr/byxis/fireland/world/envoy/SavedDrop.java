package fr.byxis.fireland.world.envoy;

import fr.byxis.fireland.common.place.BlockPlace;
import java.time.Instant;

/**
 * A drop as the database keeps it.
 *
 * @param place     where it is
 * @param kind      which drop it is
 * @param look      what its crate looks like
 * @param endsAt    when it disappears
 * @param isClaimed whether somebody already received the commands
 * @param content   the items that it still holds, written by the game
 */
record SavedDrop(BlockPlace place, EnvoyKind kind, EnvoyLook look, Instant endsAt, boolean isClaimed, byte[] content)
{
}
