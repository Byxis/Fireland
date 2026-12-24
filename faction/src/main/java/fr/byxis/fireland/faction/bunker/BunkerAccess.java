package fr.byxis.fireland.faction.bunker;

import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * What the rest of the game knows about a player who wants to enter a bunker.
 *
 * @param isSafe     tells whether the player is in a safe zone
 * @param isFighting tells whether the player is in a fight
 */
public record BunkerAccess(Predicate<Player> isSafe, Predicate<Player> isFighting)
{
}
