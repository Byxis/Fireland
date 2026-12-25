package fr.byxis.fireland.nest.definition;

import io.papermc.paper.math.FinePosition;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.bukkit.Material;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that the file of a nest says.
 *
 * @param id         its identifier, which is the name of the file and the one of the commands
 * @param name       its name for the players
 * @param icon       its icon in the menu of the nests
 * @param rating     how hard it is, from 1 to {@link #HIGHEST_RATING}
 * @param isOpen     whether the staff opened it
 * @param cooldown   how long a player waits after a success, or null for the time common to all the nests
 * @param conditions what the players need
 * @param reward     what they receive
 * @param key        the key of the side room, or null
 * @param hall       where the group arrives, in the world of the nests
 * @param entrance   where the group comes back
 * @param signals    how to start the command blocks of the map
 * @param waves      the waves, by name
 */
public record Nest(String id, NestName name, Material icon, int rating, boolean isOpen,
                   @Nullable Duration cooldown, List<EntryCondition> conditions, NestReward reward,
                   @Nullable NestKey key, FinePosition hall, Entrance entrance, Signals signals, Map<String, Wave> waves)
{
    /** The rating of the hardest nests. */
    public static final int HIGHEST_RATING = 12;

    /**
     * Copy the collections.
     */
    public Nest
    {
        conditions = List.copyOf(conditions);
        waves = Map.copyOf(waves);
    }
}
