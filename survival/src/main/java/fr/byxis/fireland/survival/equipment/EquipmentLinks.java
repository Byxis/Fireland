package fr.byxis.fireland.survival.equipment;

import java.util.Collection;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * What the equipment needs from modules that this one does not know. The plugin makes the links.
 *
 * @param isInNest    tells if a player is in a nest, where no parachute opens
 * @param teammatesOf gives the connected members of the faction of a player, without this player
 */
public record EquipmentLinks(Predicate<Player> isInNest, Function<Player, Collection<Player>> teammatesOf)
{
}
