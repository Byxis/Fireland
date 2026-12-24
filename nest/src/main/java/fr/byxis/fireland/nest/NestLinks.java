package fr.byxis.fireland.nest;

import fr.byxis.fireland.common.protection.Protections;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;
import java.util.function.ToIntFunction;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * What this module needs from the others, which never know it. The plugin links them.
 *
 * @param protections    the players that nothing can hurt, shared by the whole plugin
 * @param factionOf      gives every member of the faction of a player, themselves included, or nobody without faction
 * @param levelOf        gives the level of a player
 * @param isFighting     tells if a player is in combat
 * @param isBloodMoon    tells if the blood moon is up
 * @param respawnOf      gives the respawn point of a player
 * @param giveExperience gives points of experience
 * @param givePermission gives a permission for ever, such as the one of a pet
 */
public record NestLinks(Protections protections, Function<UUID, Set<UUID>> factionOf, ToIntFunction<Player> levelOf,
                        Predicate<Player> isFighting, BooleanSupplier isBloodMoon,
                        Function<Player, Location> respawnOf, ObjIntConsumer<Player> giveExperience,
                        BiConsumer<Player, String> givePermission)
{
}
