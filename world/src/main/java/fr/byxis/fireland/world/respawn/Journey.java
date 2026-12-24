package fr.byxis.fireland.world.respawn;

import org.jetbrains.annotations.Nullable;

/**
 * What the server remembers of the travels of a player.
 *
 * @param lastSafeZone the region of the last safe zone visited, or null before the first one
 * @param isWelcomed   whether the player already arrived for the first time
 */
public record Journey(@Nullable String lastSafeZone, boolean isWelcomed)
{
    /** The journey of a new player. */
    public static final Journey START = new Journey(null, false);

    /**
     * Remember a visit.
     *
     * @param _zone the region of the safe zone
     * @return the new journey
     */
    public Journey visit(String _zone)
    {
        return new Journey(_zone, isWelcomed);
    }

    /**
     * Remember the first arrival.
     *
     * @return the new journey
     */
    public Journey welcome()
    {
        return new Journey(lastSafeZone, true);
    }
}
