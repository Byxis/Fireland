package fr.byxis.fireland.survival.thirst;

import org.bukkit.entity.Player;

/**
 * Give the first infection to a player who drank dirty water. The infection is another part of the module.
 */
@FunctionalInterface
public interface Contamination
{
    /**
     * Infect a player, unless they are already infected or immune.
     *
     * @param _player the player
     */
    void infect(Player _player);
}
