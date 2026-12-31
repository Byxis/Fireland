package fr.byxis.fireland.trade.workshop;

import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;

/**
 * The workbenches of the connected players, kept in their session and saved with the world.
 */
public interface Workbenches
{
    /**
     * Get the workbench of a connected player.
     *
     * @param _player the player
     * @return the workbench, empty if the player is not connected
     */
    Optional<Workbench> find(UUID _player);

    /**
     * Change the workbench of a connected player.
     *
     * @param _player the player
     * @param _change gives the new workbench from the current one
     * @return the new workbench
     */
    Workbench update(UUID _player, UnaryOperator<Workbench> _change);
}
