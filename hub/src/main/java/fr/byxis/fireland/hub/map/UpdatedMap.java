package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Landmark;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * The real map, as an update sees it. Call every method on the main thread. The answers also come back there.
 */
public interface UpdatedMap
{
    /**
     * Get the last thing that an update did.
     *
     * @return the update, or empty if there was none
     */
    Optional<PlannedUpdate> last();

    /**
     * Check that a file is complete, and what it would break today.
     *
     * @param _content the file
     * @return the place that it changes, with the problems
     */
    CompletableFuture<Check> check(Path _content);

    /**
     * Copy a place of the map in a file.
     *
     * @param _area the place
     * @param _file the file
     * @return done once the file is complete
     */
    CompletableFuture<Void> save(Area _area, Path _file);

    /**
     * Make the map the same as a file.
     *
     * @param _content the file
     * @param _isExact whether the loot chests that are not in the file lose their link
     * @return done after the last block
     */
    CompletableFuture<Void> write(Path _content, boolean _isExact);

    /**
     * Write everything on the disk, then remember what was done. The order matters: after a crash, the map can only be marked
     * if its blocks are there.
     *
     * @param _last the last thing that an update did, or empty if none ever changed the map
     */
    void finish(Optional<PlannedUpdate> _last);

    /**
     * What a file would do.
     *
     * @param area     the place that it changes
     * @param problems the landmarks that would not work any more
     */
    record Check(Area area, List<Landmark> problems)
    {
        /**
         * Copy the list.
         */
        public Check
        {
            problems = List.copyOf(problems);
        }
    }
}
