package fr.byxis.fireland.hub.building;

import fr.byxis.fireland.hub.HubMessage;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * A moment of the game when nobody can start to build.
 *
 * @param isActive tells if the player is in this moment
 * @param message  why they must wait
 */
public record BuildRefusal(Predicate<Player> isActive, HubMessage message)
{
}
