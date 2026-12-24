package fr.byxis.fireland.survival;

import fr.byxis.fireland.survival.combat.CombatPermission;
import java.util.Collection;
import java.util.function.Function;
import java.util.function.Predicate;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryView;

/**
 * What this module needs from the ones that it does not know. The plugin makes the links.
 *
 * @param isInNest      tells if a player is in a nest, where no parachute opens and no fall breaks a leg
 * @param teammatesOf   gives the connected members of the faction of a player, without this player
 * @param isBunkerChest tells if a player looks at a chest of a bunker, where a filled backpack can go
 * @param fights        describes two players who fight
 */
public record SurvivalLinks(Predicate<Player> isInNest, Function<Player, Collection<Player>> teammatesOf,
                            Predicate<InventoryView> isBunkerChest, CombatPermission fights)
{
}
