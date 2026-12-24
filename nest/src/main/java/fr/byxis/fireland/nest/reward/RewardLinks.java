package fr.byxis.fireland.nest.reward;

import java.util.function.BiConsumer;
import java.util.function.ObjIntConsumer;
import org.bukkit.entity.Player;

/**
 * The rewards that belong to other modules. The plugin links them.
 *
 * @param experience gives points of experience
 * @param permission gives a permission for ever, such as the one of a pet
 */
public record RewardLinks(ObjIntConsumer<Player> experience, BiConsumer<Player, String> permission)
{
}
