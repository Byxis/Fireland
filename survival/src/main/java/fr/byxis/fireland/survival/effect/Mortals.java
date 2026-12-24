package fr.byxis.fireland.survival.effect;

import org.bukkit.GameMode;
import org.bukkit.entity.Player;

/**
 * Who the module acts on. It leaves the staff in creative or spectator mode alone.
 */
public final class Mortals
{
    private Mortals()
    {
    }

    /**
     * Tell if a player has a body that suffers.
     *
     * @param _player the player
     * @return true in survival and adventure mode
     */
    public static boolean isMortal(Player _player)
    {
        return _player.getGameMode() == GameMode.SURVIVAL || _player.getGameMode() == GameMode.ADVENTURE;
    }

    /**
     * Tell if a player can use the item in their hand. The game still sends the clicks of a spectator.
     *
     * @param _player the player
     * @return false in spectator mode
     */
    public static boolean canUseItems(Player _player)
    {
        return _player.getGameMode() != GameMode.SPECTATOR;
    }
}
