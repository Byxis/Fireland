package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;
import org.bukkit.command.CommandSender;

/**
 * Brings a build made outside the game into the world of the builders, as a new zone. Call every method on the main thread.
 */
public class MapImport
{
    private static final String SCHEMATIC = ".schem";

    private final Path m_folder;
    private final MapZones m_zones;
    private final ZoneEditor m_editor;
    private final ZoneReview m_review;
    private final ZoneWork m_work;
    private final Messages m_messages;

    /**
     * Create the import, and its folder if it is missing.
     *
     * @param _folder   where the schematics are put
     * @param _zones    every zone
     * @param _editor   knows which limits are allowed
     * @param _review   keeps a zone from being used during the work
     * @param _work     reads the schematics and writes the world
     * @param _messages the texts
     */
    public MapImport(Path _folder, MapZones _zones, ZoneEditor _editor, ZoneReview _review, ZoneWork _work, Messages _messages)
    {
        this.m_folder = _folder;
        this.m_zones = _zones;
        this.m_editor = _editor;
        this.m_review = _review;
        this.m_work = _work;
        this.m_messages = _messages;
        try
        {
            Files.createDirectories(_folder);
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("The folder of the imports cannot be created", e);
        }
    }

    /**
     * Get the schematics that are not a zone yet.
     *
     * @return their names, in order
     */
    public List<String> names()
    {
        try (Stream<Path> files = Files.list(m_folder))
        {
            return files.map(file -> file.getFileName().toString()).filter(file -> file.endsWith(SCHEMATIC))
                    .map(file -> file.substring(0, file.length() - SCHEMATIC.length()))
                    .filter(name -> MapZone.isName(name) && m_zones.find(name).isEmpty()).sorted().toList();
        }
        catch (IOException e)
        {
            throw new UncheckedIOException("The imports cannot be listed", e);
        }
    }

    /**
     * Paste a schematic at the place where it was copied, and create the zone around it. What was there in the world of the
     * builders is lost.
     *
     * @param _sender the reviewer
     * @param _name   the name of the file without its extension, which becomes the one of the zone
     */
    public void run(CommandSender _sender, String _name)
    {
        if (!MapZone.isName(_name))
        {
            m_messages.error(_sender, HubMessage.ZONE_NAME);
            return;
        }
        if (m_zones.find(_name).isPresent())
        {
            m_messages.error(_sender, HubMessage.ZONE_EXISTS, MapZone.placeholder(_name));
            return;
        }
        Path file = m_folder.resolve(_name + SCHEMATIC);
        if (!Files.exists(file))
        {
            m_messages.error(_sender, HubMessage.IMPORT_MISSING, MapZone.placeholder(_name));
            return;
        }
        m_review.work(_sender, _name, HubMessage.IMPORT_READING, () -> m_work.measure(file)
                .thenCompose(area -> paste(_sender, new MapZone(_name, area), file)),
                pasted -> pasted.ifPresent(zone -> m_editor.tell(_sender, zone, HubMessage.IMPORT_DONE)));
    }

    private CompletableFuture<Optional<MapZone>> paste(CommandSender _sender, MapZone _zone, Path _file)
    {
        if (!m_editor.accepts(_sender, _zone.name(), _zone.area()))
        {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        m_zones.put(_zone);
        return m_work.paste(_file).thenApply(done -> Optional.of(_zone));
    }
}
