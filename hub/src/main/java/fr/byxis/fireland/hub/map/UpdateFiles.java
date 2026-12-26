package fr.byxis.fireland.hub.map;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * The folder of the updates of the real map. Each one has its own folder, with its zones and what was there before. The file
 * {@code next} says what the next start does. It is written last, so a crash never leaves half an update to do.
 */
public class UpdateFiles
{
    private static final String SCHEMATIC = ".schem";

    private final Path m_updates;
    private final Path m_next;
    private final ZoneFiles m_zones;

    /**
     * Create the access, and the folder if it is missing.
     *
     * @param _folder the folder {@code map}
     * @param _zones  the approved zones
     */
    public UpdateFiles(Path _folder, ZoneFiles _zones)
    {
        this.m_updates = _folder.resolve("updates");
        this.m_next = _folder.resolve("next");
        this.m_zones = _zones;
        run("The folder of the updates cannot be created", () -> Files.createDirectories(m_updates));
    }

    /**
     * Get what the next start does.
     *
     * @return the update, or empty if there is nothing to do
     */
    public Optional<PlannedUpdate> next()
    {
        if (!Files.exists(m_next))
        {
            return Optional.empty();
        }
        try
        {
            return Optional.of(PlannedUpdate.of(Files.readString(m_next).strip()));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(m_next + " cannot be read", e);
        }
    }

    /**
     * Choose what the next start does.
     *
     * @param _update the update
     */
    public void plan(PlannedUpdate _update)
    {
        ZoneFiles.replace(m_next, file -> Files.writeString(file, _update.mark()));
    }

    /**
     * Leave nothing to do for the next start. An update that is not on the map is deleted, so its name is free again.
     *
     * @param _update what was planned
     * @param _isDone whether it is on the map
     */
    public void forget(PlannedUpdate _update, boolean _isDone)
    {
        run(m_next + " cannot be deleted", () -> Files.deleteIfExists(m_next));
        if (!_isDone && !_update.isUndo())
        {
            delete(_update.name());
        }
    }

    private void delete(String _name)
    {
        Path folder = m_updates.resolve(_name);
        run(folder + " cannot be deleted", () ->
        {
            try (Stream<Path> files = Files.walk(folder))
            {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList())
                {
                    Files.delete(file);
                }
            }
        });
    }

    /**
     * Tell if a name is already used.
     *
     * @param _name the name
     * @return whether an update has it
     */
    public boolean exists(String _name)
    {
        return Files.exists(m_updates.resolve(_name));
    }

    /**
     * Copy approved zones into a new update.
     *
     * @param _name  the name of the update
     * @param _zones the names of the zones
     */
    public void create(String _name, Collection<String> _zones)
    {
        run("The update " + _name + " cannot be written", () ->
        {
            Files.createDirectories(folderOf(_name, false));
            Files.createDirectories(folderOf(_name, true));
            for (String zone : _zones)
            {
                copyIfPresent(LootCopy.fileOf(m_zones.approved(zone)), LootCopy.fileOf(file(_name, zone, false)));
                Files.copy(m_zones.approved(zone), file(_name, zone, false));
            }
        });
    }

    private static void copyIfPresent(Path _from, Path _to) throws IOException
    {
        if (Files.exists(_from))
        {
            Files.copy(_from, _to);
        }
    }

    /**
     * Take a zone out of an update. It stays approved.
     *
     * @param _name the name of the update
     * @param _zone the name of the zone
     */
    public void leaveOut(String _name, String _zone)
    {
        Path blocks = file(_name, _zone, false);
        run(blocks + " cannot be deleted", () ->
        {
            Files.deleteIfExists(blocks);
            Files.deleteIfExists(LootCopy.fileOf(blocks));
        });
    }

    /**
     * Get the zones of an update.
     *
     * @param _name the name of the update
     * @return the names, in order
     */
    public List<String> zones(String _name)
    {
        try (Stream<Path> files = Files.list(folderOf(_name, false)))
        {
            return files.map(file -> file.getFileName().toString()).filter(file -> file.endsWith(SCHEMATIC))
                    .map(file -> file.replace(SCHEMATIC, "")).sorted().toList();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("The zones of the update " + _name + " cannot be listed", e);
        }
    }

    private Path folderOf(String _name, boolean _isBefore)
    {
        return m_updates.resolve(_name).resolve(_isBefore ? "before" : "zones");
    }

    /**
     * Get the file of a zone of an update.
     *
     * @param _name     the name of the update
     * @param _zone     the name of the zone
     * @param _isBefore whether it is what was there before the update
     * @return the file, which may not exist
     */
    public Path file(String _name, String _zone, boolean _isBefore)
    {
        return folderOf(_name, _isBefore).resolve(_zone + SCHEMATIC);
    }

    /**
     * Tell if the approved version of a zone is the one of an update. It can be newer.
     *
     * @param _name the name of the update
     * @param _zone the name of the zone
     * @return whether nothing new was approved since
     */
    public boolean isStillApproved(String _name, String _zone)
    {
        Path approved = m_zones.approved(_zone);
        Path published = file(_name, _zone, false);
        try
        {
            return Files.exists(approved) && Files.mismatch(approved, published) < 0
                    && LootCopy.read(approved).equals(LootCopy.read(published));
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(approved + " cannot be read", e);
        }
    }

    private static void run(String _error, FileTask _task)
    {
        try
        {
            _task.run();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException(_error, e);
        }
    }

    @FunctionalInterface
    private interface FileTask
    {
        void run() throws IOException;
    }
}
