package fr.byxis.fireland.nest.definition;

import io.papermc.paper.math.FinePosition;

/**
 * The place in front of a nest, where the players come back.
 *
 * @param world the name of the world
 * @param at    the position
 */
public record Entrance(String world, FinePosition at)
{
}
