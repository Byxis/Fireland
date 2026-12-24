package fr.byxis.fireland.nest.file;

import fr.byxis.fireland.nest.definition.Nest;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Every nest, as its file says. A group keeps the nest it entered, so reading the files again never touches it.
 */
public class Nests
{
    private final NestFiles m_files;
    private final Logger m_logger;
    private final SortedMap<String, NestReading> m_readings = new TreeMap<>();

    /**
     * Read the files.
     *
     * @param _files  the files
     * @param _logger reports the mistakes
     */
    public Nests(NestFiles _files, Logger _logger)
    {
        this.m_files = _files;
        this.m_logger = _logger;
        reload();
    }

    /**
     * Read every file again.
     */
    public void reload()
    {
        m_readings.clear();
        m_readings.putAll(m_files.readAll());
        for (NestReading reading : m_readings.values())
        {
            reading.mistakes().forEach(mistake -> m_logger.log(Level.SEVERE,
                    "The nest {0} stays closed: {1}", new Object[] {reading.id(), mistake}));
            reading.warnings().forEach(warning -> m_logger.log(Level.WARNING, "The nest {0}: {1}",
                    new Object[] {reading.id(), warning}));
        }
    }

    void put(NestReading _reading)
    {
        m_readings.put(_reading.id(), _reading);
    }

    void remove(String _id)
    {
        m_readings.remove(_id);
    }

    /**
     * Find a nest whose file has no mistake.
     *
     * @param _id its identifier
     * @return the nest
     */
    public Optional<Nest> find(String _id)
    {
        return Optional.ofNullable(m_readings.get(_id)).flatMap(NestReading::nest);
    }

    /**
     * Get what was read, mistakes included.
     *
     * @return the readings, by the identifier of the nest
     */
    public Map<String, NestReading> readings()
    {
        return Collections.unmodifiableMap(m_readings);
    }

    /**
     * Get the nests whose file has no mistake.
     *
     * @return the nests, from the easiest to the hardest
     */
    public List<Nest> all()
    {
        return m_readings.values().stream().flatMap(reading -> reading.nest().stream())
                .sorted(Comparator.comparingInt(Nest::rating).thenComparing(Nest::id)).toList();
    }
}
