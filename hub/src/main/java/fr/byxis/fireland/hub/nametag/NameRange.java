package fr.byxis.fireland.hub.nametag;

import java.util.Set;
import java.util.stream.Collectors;
import org.bukkit.Location;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

/**
 * The distance under which everyone reads the name above a head, read from the {@code names} section of {@code hub.yml}.
 *
 * @param blocks the distance, in blocks
 */
public record NameRange(int blocks)
{
    private static final String BLOCKS = "names.visible-within-blocks";

    /**
     * Read the distance.
     *
     * @param _file the content of the file
     * @return the range
     * @throws IllegalStateException if the distance is not a whole number above zero
     */
    public static NameRange from(ConfigurationSection _file)
    {
        if (!_file.isInt(BLOCKS) || _file.getInt(BLOCKS) <= 0)
        {
            throw new IllegalStateException("hub.yml: " + BLOCKS + " is not a whole number above zero");
        }
        return new NameRange(_file.getInt(BLOCKS));
    }

    /**
     * Find who is close enough to have their name read by a player.
     *
     * @param _viewer the player who looks
     * @return the names of the other players within reach
     */
    public Set<String> around(Player _viewer)
    {
        Location from = _viewer.getLocation();
        return from.getWorld().getPlayers().stream()
                .filter(player -> !player.equals(_viewer))
                .filter(player -> player.getLocation().distanceSquared(from) <= (double) blocks * blocks)
                .map(Player::getName)
                .collect(Collectors.toSet());
    }
}
