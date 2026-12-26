package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Landmark;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The long works on a zone, without any world, for the tests. The file of a zone holds the name of its builder. This class
 * contains no test.
 */
public class FakeWork implements ZoneWork
{
    private final ZoneFiles m_files;
    private final List<Landmark> m_problems = new ArrayList<>();
    private CompletableFuture<ZoneDifference> m_comparison = CompletableFuture.completedFuture(new ZoneDifference(12, 0));
    private CompletableFuture<Void> m_copy = CompletableFuture.completedFuture(null);

    /**
     * Create the works.
     *
     * @param _files where the approved zones go
     */
    public FakeWork(ZoneFiles _files)
    {
        this.m_files = _files;
    }

    void compareWith(CompletableFuture<ZoneDifference> _comparison)
    {
        m_comparison = _comparison;
    }

    void copyWith(CompletableFuture<Void> _copy)
    {
        m_copy = _copy;
    }

    List<Landmark> problems()
    {
        return m_problems;
    }

    @Override
    public CompletableFuture<ZoneDifference> compare(Area _zone)
    {
        return m_comparison;
    }

    @Override
    public CompletableFuture<List<Landmark>> findProblems(Area _zone)
    {
        return CompletableFuture.completedFuture(List.copyOf(m_problems));
    }

    @Override
    public CompletableFuture<List<Landmark>> freeze(MapZone _zone, boolean _isConfirmed)
    {
        List<Landmark> refused = m_problems.stream().filter(problem -> !_isConfirmed || !problem.kind().canDisappear()).toList();
        if (refused.isEmpty())
        {
            m_files.approve(_zone.name(), Set.of(), file -> Files.writeString(file, _zone.author()));
        }
        return m_copy.thenApply(done -> refused);
    }

    @Override
    public CompletableFuture<Void> refresh(MapZone _zone)
    {
        return m_copy;
    }

    /** The file holds the first column of its place. */
    @Override
    public CompletableFuture<Area> measure(Path _schematic)
    {
        try
        {
            return CompletableFuture.completedFuture(FakeMap.areaAt(Integer.parseInt(Files.readString(_schematic))));
        }
        catch (IOException e)
        {
            return CompletableFuture.failedFuture(e);
        }
    }

    @Override
    public CompletableFuture<Void> paste(Path _schematic)
    {
        return m_copy;
    }
}
