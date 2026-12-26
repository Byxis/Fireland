package fr.byxis.fireland.hub.landmark;

import fr.byxis.fireland.core.message.Messages;
import java.util.List;
import java.util.stream.Stream;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

/**
 * Writes the name of each landmark at its place in the world of the builders, so they see what they must not cover. The names
 * are never saved: they come back with their chunk.
 */
public class LandmarkNames implements Listener
{
    private static final int CHUNK_BITS = 4;
    private static final double CENTER = 0.5;
    private static final double HEIGHT = 1.4;

    private final NamespacedKey m_key;
    private final String m_build;
    private final MapLandmarks m_landmarks;
    private final ChunkLandmarks m_chunks;
    private final LootLinks m_loot;
    private final Messages m_messages;

    /**
     * Create the names.
     *
     * @param _plugin    the plugin that marks them, so no update copies them
     * @param _build     the name of the world of the builders
     * @param _landmarks the landmarks of the map
     * @param _chunks    finds the entrances of the nests
     * @param _loot      knows the chests linked in the world of the builders
     * @param _messages  the texts
     */
    public LandmarkNames(Plugin _plugin, String _build, MapLandmarks _landmarks, ChunkLandmarks _chunks, LootLinks _loot,
                         Messages _messages)
    {
        this.m_key = new NamespacedKey(_plugin, "landmark");
        this.m_build = _build;
        this.m_landmarks = _landmarks;
        this.m_chunks = _chunks;
        this.m_loot = _loot;
        this.m_messages = _messages;
    }

    /**
     * Write the names of a chunk.
     *
     * @param _event the chunk whose entities are there
     */
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent _event)
    {
        show(_event.getChunk(), _event.getEntities());
    }

    /**
     * Write the names of the chunks that were loaded before the plugin.
     *
     * @param _world the world of the builders
     */
    public void showLoaded(World _world)
    {
        Stream.of(_world.getLoadedChunks()).filter(Chunk::isEntitiesLoaded)
                .forEach(chunk -> show(chunk, List.of(chunk.getEntities())));
    }

    private void show(Chunk _chunk, List<Entity> _entities)
    {
        World world = _chunk.getWorld();
        if (world.getName().equals(m_build))
        {
            Stream.of(m_landmarks.all(), m_landmarks.lootOf(m_loot.in(m_build)), m_chunks.nestsAmong(_entities))
                    .flatMap(found -> found)
                    .filter(landmark -> landmark.x() >> CHUNK_BITS == _chunk.getX() && landmark.z() >> CHUNK_BITS == _chunk.getZ())
                    .map(Label::of).distinct().forEach(label -> write(world, label));
        }
    }

    private void write(World _world, Label _label)
    {
        Location place = new Location(_world, _label.x() + CENTER, _label.y() + HEIGHT, _label.z() + CENTER);
        _world.spawn(place, TextDisplay.class, text ->
        {
            text.text(m_messages.textInEveryLanguage(_label.kind().title(), Placeholder.unparsed("name", _label.name())));
            text.setBillboard(Display.Billboard.CENTER);
            text.setPersistent(false);
            text.getPersistentDataContainer().set(m_key, PersistentDataType.STRING, _label.kind().name());
        });
    }

    private record Label(LandmarkKind kind, String name, int x, int y, int z)
    {
        private static Label of(Landmark _landmark)
        {
            return new Label(_landmark.kind(), _landmark.name(), _landmark.x(), _landmark.y(), _landmark.z());
        }
    }
}
