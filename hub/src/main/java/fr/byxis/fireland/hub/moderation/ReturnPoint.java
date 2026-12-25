package fr.byxis.fireland.hub.moderation;

import fr.byxis.fireland.common.place.Place;
import java.util.Optional;
import org.bukkit.GameMode;

/**
 * What the staff mode gives back to a moderator. The inventory is not here, because the mode never moves it.
 *
 * @param place  where they come back to, or empty if it could not be read
 * @param mode   their game mode
 * @param flight what they could do in the air
 */
public record ReturnPoint(Optional<Place> place, GameMode mode, Flight flight)
{
    /** For a moderator whose data could not be read: the respawn point, as a normal player. */
    static final ReturnPoint UNKNOWN = new ReturnPoint(Optional.empty(), GameMode.SURVIVAL, Flight.NONE);
}
