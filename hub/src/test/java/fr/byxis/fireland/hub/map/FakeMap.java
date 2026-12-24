package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.Landmark;
import fr.byxis.fireland.hub.landmark.LandmarkKind;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

/**
 * A real map in memory for the tests. A file holds the first column of its zone, then what is built there, such as
 * {@code 0 house}. The word {@code damaged} makes a file unreadable. This class contains no test.
 */
class FakeMap implements UpdatedMap
{
    static final String DAMAGED = "damaged";

    private final Map<Integer, String> m_places = new TreeMap<>();
    private final Map<String, List<Landmark>> m_problems = new HashMap<>();
    private Optional<PlannedUpdate> m_last = Optional.empty();
    private int m_writesBeforeFailure = Integer.MAX_VALUE;
    private int m_failures;
    private CompletableFuture<Void> m_disk = CompletableFuture.completedFuture(null);

    void build(int _place, String _content)
    {
        m_places.put(_place, _content);
    }

    Map<Integer, String> places()
    {
        return m_places;
    }

    void refuse(String _content, LandmarkKind _kind)
    {
        m_problems.put(_content, List.of(new Landmark(_kind, "north", 1, 64, 1, blocks -> false)));
    }

    void failAfter(int _writes, int _failures)
    {
        m_writesBeforeFailure = _writes;
        m_failures = _failures;
    }

    void waitFor(CompletableFuture<Void> _disk)
    {
        m_disk = _disk;
    }

    @Override
    public Optional<PlannedUpdate> last()
    {
        return m_last;
    }

    @Override
    public CompletableFuture<Check> check(Path _content)
    {
        return m_disk.thenApply(done ->
        {
            String[] words = read(_content);
            return new Check(areaAt(Integer.parseInt(words[0])), m_problems.getOrDefault(words[1], List.of()));
        });
    }

    static Area areaAt(int _place)
    {
        return new Area(_place, 0, _place + 9, 9);
    }

    private static String[] read(Path _content)
    {
        try
        {
            String[] words = Files.readString(_content).split(" ");
            if (words[1].equals(DAMAGED))
            {
                throw new IllegalStateException("Damaged file");
            }
            return words;
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(e);
        }
    }

    @Override
    public CompletableFuture<Void> save(Area _area, Path _file)
    {
        ZoneFiles.replace(_file, file -> Files.writeString(file, _area.minX() + " " + m_places.get(_area.minX())));
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public CompletableFuture<Void> write(Path _content, boolean _isExact)
    {
        if (m_writesBeforeFailure <= 0 && m_failures > 0)
        {
            m_failures--;
            return CompletableFuture.failedFuture(new IllegalStateException("The world refuses"));
        }
        m_writesBeforeFailure--;
        String[] words = read(_content);
        m_places.put(Integer.parseInt(words[0]), words[1]);
        return CompletableFuture.completedFuture(null);
    }

    @Override
    public void finish(Optional<PlannedUpdate> _last)
    {
        m_last = _last;
    }
}
