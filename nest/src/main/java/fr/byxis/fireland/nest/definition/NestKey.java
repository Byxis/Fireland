package fr.byxis.fireland.nest.definition;

import io.papermc.paper.math.BlockPosition;

/**
 * The key that opens the side room of a nest.
 *
 * @param item the identifier of the key in the catalog
 * @param door one of the two blocks of the iron door
 */
public record NestKey(String item, BlockPosition door)
{
}
