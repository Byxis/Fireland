package fr.byxis.fireland.survival.hallucination;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * What the game shows and plays to one player alone. Nothing of it exists on the server.
 */
public interface Illusions
{
    /**
     * Tell if a wall hides a place from a player.
     *
     * @param _player the player
     * @param _place  the place
     * @return true if nothing is between the eyes of the player and the place
     */
    boolean isInSight(Player _player, Location _place);

    /**
     * Play one step, with the sound of the ground under the player.
     *
     * @param _player who hears it
     * @param _place  where it comes from
     */
    void playStep(Player _player, Location _place);

    /**
     * Show a creature, which growls once.
     *
     * @param _player who sees it
     * @param _place  where, with the direction that it faces
     * @return its number, to turn it and to hide it
     */
    int show(Player _player, Location _place);

    /**
     * Turn the head of a creature.
     *
     * @param _player who sees it
     * @param _id     its number
     * @param _yaw    the direction, in degrees
     */
    void turn(Player _player, int _id, float _yaw);

    /**
     * Make a creature vanish. It does nothing when the player no longer sees it.
     *
     * @param _player who sees it
     * @param _id     its number
     */
    void hide(Player _player, int _id);
}
