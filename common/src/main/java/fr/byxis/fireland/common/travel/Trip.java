package fr.byxis.fireland.common.travel;

import java.util.function.BooleanSupplier;
import org.bukkit.Location;

/**
 * A teleport that a player waits for.
 *
 * @param destination where the player goes
 * @param seconds     how long the player waits without moving
 * @param isAllowed   tells if the player can still leave, each second and one last time before the teleport. When it
 *                    refuses, it tells the player why
 * @param onArrival   what happens in the same tick as the teleport, such as the payment. It is skipped if the game
 *                    refuses the teleport
 */
public record Trip(Location destination, int seconds, BooleanSupplier isAllowed, Runnable onArrival)
{
    /**
     * Copy the destination, which can change.
     */
    public Trip
    {
        if (seconds < 0)
        {
            throw new IllegalArgumentException("A trip cannot start in the past: " + seconds);
        }
        destination = destination.clone();
    }

    @Override
    public Location destination()
    {
        return destination.clone();
    }
}
