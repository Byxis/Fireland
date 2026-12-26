package fr.byxis.fireland.common.time;

import java.time.ZoneId;

/**
 * The time that the players read on their own clock.
 */
public final class PlayerTime
{
    /** The time zone of the players, whatever the one of the machine is. */
    public static final ZoneId ZONE = ZoneId.of("Europe/Paris");

    private PlayerTime()
    {
    }
}
