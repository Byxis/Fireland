package fr.byxis.fireland.hub.moderation;

import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Ends properly what a moderator was doing in the game, so the staff mode is never refused.
 *
 * @param actions what stops an activity, such as a combat or a trip
 * @param exits   what stops a visit, and gives where its exit leads if the player was there, such as a nest or a bunker
 */
public record Interruption(List<Consumer<Player>> actions, List<Function<Player, Optional<Location>>> exits)
{
    /**
     * Stop everything.
     *
     * @param _player the moderator
     * @return where the normal exit leads, or empty if the player was in no closed place
     */
    public Optional<Location> stopAll(Player _player)
    {
        _player.closeInventory();
        _player.leaveVehicle();
        actions.forEach(action -> action.accept(_player));
        return exits.stream().flatMap(exit -> Stream.ofNullable(exit.apply(_player).orElse(null))).findFirst();
    }
}
