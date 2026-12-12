package fr.byxis.analytics.tool;

import fr.byxis.fireland.Fireland;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import org.bukkit.Bukkit;
import org.bukkit.ChunkSnapshot;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Render a world, seen from above, into a PNG image that serves as the background of the heatmaps.
 * The scan covers a {@link MapArea} and runs on the main thread a few milliseconds per tick,
 * so the server keeps running while it progresses. Only one scan runs at a time.
 */
public class AsyncMapScanner
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final int CHUNK_SIZE = 16;
    private static final int PROGRESS_STEP_PERCENT = 5;
    private static final long TICK_BUDGET_MILLIS = 30;

    private final Fireland m_fireland;
    private volatile boolean m_scanning;

    /**
     * Create the scanner.
     *
     * @param _fireland the plugin, used to schedule the scan and to locate its data folder
     */
    public AsyncMapScanner(Fireland _fireland)
    {
        this.m_fireland = _fireland;
    }

    /**
     * Start scanning a world chunk by chunk and save the map in the plugin folder.
     * Chunks that were never generated are left black, so the scan does not generate them.
     *
     * @param _layer    the world to scan and the name of the layer
     * @param _area     the part of the world to draw and its scale
     * @param _yMin     the lowest height scanned
     * @param _yMax     the highest height scanned: the first visible block found going down from it is drawn
     * @param _listener told about the progress and the end of the scan
     * @return false if a scan is already running
     */
    public boolean startScan(MapLayer _layer, MapArea _area, int _yMin, int _yMax, ScanListener _listener)
    {
        if (m_scanning)
        {
            return false;
        }
        m_scanning = true;

        if (LOGGER.isLoggable(Level.INFO))
        {
            LOGGER.info("Starting async map scan: " + _layer.getMapFileName());
        }
        new ScanTask(_layer, _area, _yMin, _yMax, _listener).runTaskTimer(m_fireland, 0L, 1L);
        return true;
    }

    private boolean saveImage(BufferedImage _image, MapLayer _layer)
    {
        File output = new File(m_fireland.getDataFolder(), _layer.getMapFileName());
        try
        {
            ImageIO.write(_image, "png", output);
            if (LOGGER.isLoggable(Level.INFO))
            {
                LOGGER.info("Map scan completed. Output: " + output.getAbsolutePath());
            }
            return true;
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Could not save the scanned map", e);
            return false;
        }
    }

    /**
     * The repeating task that draws a few chunks of the map on each tick.
     */
    private final class ScanTask extends BukkitRunnable
    {
        private final World m_world;
        private final MapArea m_area;
        private final MapLayer m_layer;
        private final ScanListener m_listener;
        private final TopViewPainter m_painter;
        private final int m_firstChunkX;
        private final int m_firstChunkZ;
        private final int m_chunksPerRow;
        private final long m_chunkCount;
        private final long m_startMillis = System.currentTimeMillis();
        private long m_processedChunks;
        private int m_nextProgress = PROGRESS_STEP_PERCENT;

        private ScanTask(MapLayer _layer, MapArea _area, int _yMin, int _yMax, ScanListener _listener)
        {
            this.m_world = _layer.getWorld();
            this.m_area = _area;
            this.m_layer = _layer;
            this.m_listener = _listener;
            int yMin = Math.max(_yMin, m_world.getMinHeight());
            int yMax = Math.min(_yMax, m_world.getMaxHeight() - 1);
            this.m_painter = new TopViewPainter(_area, yMin, yMax);
            this.m_firstChunkX = Math.floorDiv(_area.getMinX(), CHUNK_SIZE);
            this.m_firstChunkZ = Math.floorDiv(_area.getMinZ(), CHUNK_SIZE);
            this.m_chunksPerRow = Math.ceilDiv(_area.getMaxX(), CHUNK_SIZE) - m_firstChunkX;
            this.m_chunkCount = (long) m_chunksPerRow * (Math.ceilDiv(_area.getMaxZ(), CHUNK_SIZE) - m_firstChunkZ);
        }

        @Override
        public void run()
        {
            long deadline = System.currentTimeMillis() + TICK_BUDGET_MILLIS;
            while (System.currentTimeMillis() < deadline)
            {
                if (m_processedChunks >= m_chunkCount)
                {
                    finish();
                    return;
                }
                int chunkX = m_firstChunkX + (int) (m_processedChunks % m_chunksPerRow);
                int chunkZ = m_firstChunkZ + (int) (m_processedChunks / m_chunksPerRow);
                m_processedChunks++;
                scanChunk(chunkX, chunkZ);
                reportProgress();
            }
        }

        private void scanChunk(int _chunkX, int _chunkZ)
        {
            int fromX = m_area.firstPixelX(_chunkX * CHUNK_SIZE);
            int toX = m_area.firstPixelX((_chunkX + 1) * CHUNK_SIZE);
            int fromY = m_area.firstPixelY(_chunkZ * CHUNK_SIZE);
            int toY = m_area.firstPixelY((_chunkZ + 1) * CHUNK_SIZE);
            if (fromX >= toX || fromY >= toY)
            {
                return;
            }
            if (!m_world.isChunkGenerated(_chunkX, _chunkZ))
            {
                m_painter.skipColumns(fromX, toX);
                return;
            }

            ChunkSnapshot chunk = m_world.getChunkAt(_chunkX, _chunkZ).getChunkSnapshot(false, false, false);
            for (int x = fromX; x < toX; x++)
            {
                for (int y = fromY; y < toY; y++)
                {
                    m_painter.paintPixel(chunk, x, y);
                }
            }
        }

        private void reportProgress()
        {
            int percent = (int) (m_processedChunks * 100 / m_chunkCount);
            if (percent < m_nextProgress)
            {
                return;
            }
            m_nextProgress = percent - percent % PROGRESS_STEP_PERCENT + PROGRESS_STEP_PERCENT;
            if (LOGGER.isLoggable(Level.INFO))
            {
                LOGGER.info("Map scan " + m_layer.getMapFileName() + ": " + percent + "%");
            }
            m_listener.onProgress(percent);
        }

        private void finish()
        {
            cancel();
            m_scanning = false;
            Bukkit.getScheduler().runTaskAsynchronously(m_fireland, () ->
            {
                boolean saved = saveImage(m_painter.getImage(), m_layer);
                Bukkit.getScheduler().runTask(m_fireland, () -> reportEnd(saved));
            });
        }

        private void reportEnd(boolean _saved)
        {
            if (_saved)
            {
                m_listener.onCompleted(Duration.ofMillis(System.currentTimeMillis() - m_startMillis));
            }
            else
            {
                m_listener.onSaveFailed();
            }
        }
    }
}
