package fr.byxis.fireland.hub.moderation;

import org.bukkit.entity.Player;

/**
 * What a player could do in the air before the staff mode, because the game forgets it when the game mode changes.
 */
public enum Flight
{
    /** The player only walks. */
    NONE,
    /** The player can fly, and was on the ground. */
    ALLOWED,
    /** The player was flying. */
    ACTIVE;

    /**
     * Read it from a player.
     *
     * @param _player the player
     * @return what they can do now
     */
    public static Flight of(Player _player)
    {
        if (_player.isFlying())
        {
            return ACTIVE;
        }
        return _player.getAllowFlight() ? ALLOWED : NONE;
    }

    /**
     * Give it back to a player who has their game mode again.
     *
     * @param _player the player
     */
    public void giveTo(Player _player)
    {
        if (this != NONE)
        {
            _player.setAllowFlight(true);
            _player.setFlying(this == ACTIVE);
        }
    }
}
