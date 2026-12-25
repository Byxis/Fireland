package fr.byxis.fireland.hub.menu;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * The numbers of a player that the drawn menu shows.
 *
 * @param money  the money they carry
 * @param tokens their tokens, or nothing if the database did not give them yet
 * @param level  their level
 */
public record MenuFigures(BigDecimal money, Optional<Integer> tokens, int level)
{
}
