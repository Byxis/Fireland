package fr.byxis.fireland.faction.bunker;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.BoundingBox;

/**
 * The chunks of a bunker. They are loaded in the background, because creating new ones takes seconds, and stay loaded until
 * the work is done.
 */
class SiteGround
{
    private static final int CHUNK_BITS = 4;

    private final Plugin m_plugin;
    private final List<Chunk> m_chunks = new ArrayList<>();
    private final CompletableFuture<Void> m_loading;

    /**
     * Start to load the chunks.
     *
     * @param _plugin the plugin that keeps them loaded
     * @param _world  the world of the bunkers
     * @param _site   where the bunker stands
     */
    SiteGround(Plugin _plugin, World _world, BoundingBox _site)
    {
        this.m_plugin = _plugin;
        List<CompletableFuture<Void>> loadings = new ArrayList<>();
        int lastX = (int) _site.getMaxX() >> CHUNK_BITS;
        int lastZ = (int) _site.getMaxZ() >> CHUNK_BITS;
        for (int x = (int) _site.getMinX() >> CHUNK_BITS; x <= lastX; x++)
        {
            for (int z = (int) _site.getMinZ() >> CHUNK_BITS; z <= lastZ; z++)
            {
                loadings.add(_world.getChunkAtAsync(x, z).thenAccept(this::keep));
            }
        }
        this.m_loading = CompletableFuture.allOf(loadings.toArray(CompletableFuture[]::new));
    }

    /**
     * Tell whether every chunk is loaded.
     *
     * @return true if the work can start
     * @throws java.util.concurrent.CompletionException if a chunk cannot be loaded
     */
    boolean isLoaded()
    {
        if (m_loading.isCompletedExceptionally())
        {
            m_loading.join();
        }
        return m_loading.isDone();
    }

    /**
     * Let the server unload the chunks again.
     */
    void release()
    {
        m_chunks.forEach(chunk -> chunk.removePluginChunkTicket(m_plugin));
        m_chunks.clear();
    }

    private void keep(Chunk _chunk)
    {
        _chunk.addPluginChunkTicket(m_plugin);
        m_chunks.add(_chunk);
    }
}
