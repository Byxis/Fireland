package fr.byxis.fireland.world;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.world.respawn.Side;
import java.util.function.Consumer;
import java.util.function.Function;
import org.bukkit.entity.Player;

/**
 * What this module needs from the ones that it does not know.
 *
 * @param protections the protected players of the whole plugin
 * @param side        gives the nation of a player
 * @param welcomeGift gives a new player what they need at the start
 */
public record WorldLinks(Protections protections, Function<Player, Side> side, Consumer<Player> welcomeGift)
{
}
