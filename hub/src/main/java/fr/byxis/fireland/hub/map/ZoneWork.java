package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Landmark;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * The long works on a zone. Call every method on the main thread. The answers also come back there.
 */
public interface ZoneWork
{
    /**
     * Compare a zone, and what is around it, with the real map.
     *
     * @param _zone the limits of the zone
     * @return the difference, later
     */
    CompletableFuture<ZoneDifference> compare(Area _zone);

    /**
     * Find what the zone would break on the real map.
     *
     * @param _zone the limits of the zone
     * @return the landmarks that would not work any more, later
     */
    CompletableFuture<List<Landmark>> findProblems(Area _zone);

    /**
     * Freeze a zone in its file, with its biomes, its decoration and its loot chests. Nothing is written if the zone breaks a
     * landmark.
     *
     * @param _zone        the zone
     * @param _isConfirmed whether the reviewer accepts to lose the landmarks that can disappear
     * @return the landmarks that prevent it, or an empty list once the file is complete
     */
    CompletableFuture<List<Landmark>> freeze(MapZone _zone, boolean _isConfirmed);

    /**
     * Copy the real map into a zone. The work of the builders there is lost.
     *
     * @param _zone the zone
     * @return done once the zone is the same as the real map
     */
    CompletableFuture<Void> refresh(MapZone _zone);

    /**
     * Read the place of a schematic.
     *
     * @param _schematic the file
     * @return the place that it fills, later
     */
    CompletableFuture<Area> measure(Path _schematic);

    /**
     * Paste a schematic in the world of the builders, at its own place. The blocks above and below it do not change.
     *
     * @param _schematic the file
     * @return done after the last block
     */
    CompletableFuture<Void> paste(Path _schematic);
}
