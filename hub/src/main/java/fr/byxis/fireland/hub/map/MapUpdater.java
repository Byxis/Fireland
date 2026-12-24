package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Landmark;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.function.Function;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Changes the real map at the start of the server, before the first player enters. What was there before is saved first, so an
 * error or an undo brings it back. After a crash, the next start does the same update again: the blocks that are already there
 * are not different any more.
 */
public class MapUpdater
{
    private final UpdateFiles m_files;
    private final MapZones m_zones;
    private final UpdatedMap m_map;
    private final Logger m_logger;
    private final List<String> m_leftOut = new ArrayList<>();
    private volatile UpdateState m_state;

    /**
     * Create the updater. The players wait from now on if there is something to do.
     *
     * @param _files  the folder of the updates
     * @param _zones  every zone
     * @param _map    the real map
     * @param _logger where each step is written
     */
    public MapUpdater(UpdateFiles _files, MapZones _zones, UpdatedMap _map, Logger _logger)
    {
        this.m_files = _files;
        this.m_zones = _zones;
        this.m_map = _map;
        this.m_logger = _logger;
        this.m_state = _files.next().isPresent() ? UpdateState.RUNNING : UpdateState.NOTHING;
    }

    /**
     * Tell what happened to the real map at this start. It can be read from any thread.
     *
     * @return the state
     */
    public UpdateState state()
    {
        return m_state;
    }

    /**
     * Get the zones that stayed out of the update because they would break something. Call it on the main thread.
     *
     * @return the names of the zones, which are still approved
     */
    public List<String> leftOut()
    {
        return List.copyOf(m_leftOut);
    }

    /**
     * Do what was planned. Call it once, on the main thread, when the worlds are loaded.
     */
    public void run()
    {
        Optional<PlannedUpdate> next = m_files.next();
        if (next.isEmpty())
        {
            return;
        }
        PlannedUpdate update = next.get();
        m_logger.log(Level.INFO, "The real map changes: {0}. The players wait", update.mark());
        start(() -> isDone(update) ? CompletableFuture.completedFuture(null) : change(update))
                .thenRun(() -> close(update))
                .whenComplete((done, failure) ->
                {
                    if (failure != null)
                    {
                        m_state = UpdateState.STUCK;
                        m_logger.log(Level.SEVERE, "The real map may be half changed, so nobody can enter. Correct the cause, then"
                                + " start the server again", failure);
                    }
                });
    }

    private boolean isDone(PlannedUpdate _update)
    {
        return m_map.last().filter(_update::equals).isPresent();
    }

    private static CompletableFuture<Void> start(Step _step)
    {
        return CompletableFuture.<Void>completedFuture(null).thenCompose(nothing -> _step.run());
    }

    private CompletableFuture<Void> change(PlannedUpdate _update)
    {
        return start(() -> prepare(_update)).handle((done, failure) -> failure).thenCompose(failure ->
        {
            if (failure != null)
            {
                m_logger.log(Level.SEVERE, "The update cannot be read or prepared. The map did not change", failure);
            }
            if (failure != null || m_files.zones(_update.name()).isEmpty())
            {
                m_state = UpdateState.FAILED;
                return CompletableFuture.completedFuture(null);
            }
            return write(_update);
        });
    }

    private CompletableFuture<Void> prepare(PlannedUpdate _update)
    {
        return forEach(_update, zone -> m_map.check(content(_update, zone)).thenCompose(check ->
        {
            Path before = m_files.file(_update.name(), zone, true);
            if (Files.exists(before))
            {
                return CompletableFuture.completedFuture(null);
            }
            List<Landmark> problems = check.problems().stream().filter(problem -> !problem.kind().canDisappear()).toList();
            if (problems.isEmpty())
            {
                return m_map.save(check.area(), before);
            }
            leaveOut(_update, zone, problems);
            return CompletableFuture.completedFuture(null);
        }));
    }

    private void leaveOut(PlannedUpdate _update, String _zone, List<Landmark> _problems)
    {
        for (Landmark problem : _problems)
        {
            m_logger.log(Level.WARNING, "The zone {0} stays out of the update, because it would break {1} {2} at {3} {4} {5}",
                    new Object[] {_zone, problem.kind(), problem.name(), Integer.toString(problem.x()),
                            Integer.toString(problem.y()), Integer.toString(problem.z())});
        }
        m_files.leaveOut(_update.name(), _zone);
        m_leftOut.add(_zone);
    }

    private Path content(PlannedUpdate _update, String _zone)
    {
        return m_files.file(_update.name(), _zone, _update.isUndo());
    }

    private CompletableFuture<Void> write(PlannedUpdate _update)
    {
        Optional<PlannedUpdate> last = m_map.last();
        return start(() -> forEach(_update, zone -> m_map.write(content(_update, zone), _update.isUndo())))
                .thenRun(() -> m_map.finish(Optional.of(_update)))
                .handle((done, failure) -> failure).thenCompose(failure ->
                {
                    if (failure == null)
                    {
                        return CompletableFuture.completedFuture(null);
                    }
                    m_logger.log(Level.SEVERE, "The update stopped in the middle. The map goes back to what it was", failure);
                    PlannedUpdate reverse = new PlannedUpdate(_update.name(), !_update.isUndo());
                    return forEach(reverse, zone -> m_map.write(content(reverse, zone), reverse.isUndo())).thenRun(() ->
                    {
                        m_map.finish(last);
                        m_state = UpdateState.FAILED;
                    });
                });
    }

    private CompletableFuture<Void> forEach(PlannedUpdate _update, Function<String, CompletableFuture<Void>> _step)
    {
        CompletableFuture<Void> steps = CompletableFuture.completedFuture(null);
        for (String zone : m_files.zones(_update.name()))
        {
            steps = steps.thenCompose(done -> _step.apply(zone));
        }
        return steps;
    }

    private void close(PlannedUpdate _update)
    {
        boolean isDone = m_state != UpdateState.FAILED;
        if (isDone && !_update.isUndo())
        {
            List<String> zones = m_files.zones(_update.name());
            zones.stream().filter(zone -> m_files.isStillApproved(_update.name(), zone)).forEach(m_zones::markPublished);
        }
        m_files.forget(_update, isDone);
        if (isDone)
        {
            m_state = UpdateState.DONE;
            m_logger.log(Level.INFO, "The real map changed: {0}. The players can enter", _update.mark());
        }
    }

    @FunctionalInterface
    private interface Step
    {
        CompletableFuture<Void> run();
    }
}
