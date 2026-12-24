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
}
