package fr.byxis.fireland.world;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.world.respawn.Side;
import java.util.OptionalInt;
import java.util.function.BiFunction;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.ObjDoubleConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.bukkit.entity.Player;

/**
 * What this module needs from the ones that it does not know.
 *
 * @param protections  the protected players of the whole plugin
 * @param travels      the players of the whole plugin who wait for a teleport
 * @param side         gives the nation of a player
 * @param welcomeGift  gives a new player what they need at the start
 * @param missingLevel gives the level of a shop, by its name, or nothing if the player has reached it
 * @param isInCombat   tells if a player is fighting another one
 * @param isInfected   tells if a player is infected
 * @param noise        brings to a player the monsters that hear them from a distance in blocks
 * @param level        gives the level of a player
 */
public record WorldLinks(Protections protections, Travels travels, Function<Player, Side> side,
                         Consumer<Player> welcomeGift, BiFunction<Player, String, OptionalInt> missingLevel,
                         Predicate<Player> isInCombat, Predicate<Player> isInfected,
                         ObjDoubleConsumer<Player> noise, ToIntFunction<Player> level)
{
}
