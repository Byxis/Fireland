package fr.byxis.fireland.world.door;

import java.util.Optional;

/**
 * A kind of block that opens the iron door next to it.
 *
 * @param pass    the pass it asks for, or nothing if it reads the hand
 * @param seconds how long the door stays open
 */
public record Reader(Optional<Pass> pass, int seconds)
{
}
