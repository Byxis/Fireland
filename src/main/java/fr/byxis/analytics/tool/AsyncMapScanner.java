package fr.byxis.analytics.tool;

import fr.byxis.fireland.Fireland;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.imageio.ImageIO;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Render the main world, seen from above, into a PNG image that serves as the background of the heatmaps.
 * The scan covers a fixed square area and runs on the main thread a few milliseconds per tick,
 * so the server keeps running while it progresses. Only one scan runs at a time.
 */
public class AsyncMapScanner
{
    private static final Logger LOGGER = Logger.getLogger("Fireland");
    private static final String WORLD_NAME = "world";
    private static final int MIN_X = -5000;
    private static final int MAX_X = 5000;
    private static final int MIN_Z = -5000;
    private static final int MAX_Z = 5000;
    private static final long TICK_BUDGET_MILLIS = 30;

    private final Fireland m_fireland;
    private final HeatMapRenderer m_renderer = new HeatMapRenderer();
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
     * Start scanning the world column by column and save the result as map_&lt;layer&gt;.png in the plugin folder.
     * Chunks that were never generated are left black, so the scan does not generate them.
     *
     * @param _layerName the name of the layer, used in the output file name
     * @param _yMin      the lowest height scanned
     * @param _yMax      the highest height scanned: the first block found going down from it is drawn
     * @return false if the world is missing or a scan is already running
     */
    public boolean startScan(String _layerName, int _yMin, int _yMax)
    {
        World world = Bukkit.getWorld(WORLD_NAME);
        if (world == null || m_scanning)
        {
            LOGGER.warning("Cannot start map scan: world missing or a scan is already running.");
            return false;
        }
        m_scanning = true;

        if (LOGGER.isLoggable(Level.INFO))
        {
            LOGGER.info("Starting async map scan for layer: " + _layerName);
        }
        new ScanTask(world, _layerName, _yMin, _yMax).runTaskTimer(m_fireland, 0L, 1L);
        return true;
    }

    /**
     * Get the X coordinate of the world drawn at the left edge of the map.
     *
     * @return the smallest X coordinate scanned
     */
    public int getMinX()
    {
        return MIN_X;
    }

    /**
     * Get the Z coordinate of the world drawn at the top edge of the map.
     *
     * @return the smallest Z coordinate scanned
     */
    public int getMinZ()
    {
        return MIN_Z;
    }

    private void saveImage(BufferedImage _image, String _layerName)
    {
        File output = new File(m_fireland.getDataFolder(), "map_" + _layerName + ".png");
        try
        {
            ImageIO.write(_image, "png", output);
            if (LOGGER.isLoggable(Level.INFO))
            {
                LOGGER.info("Map scan for layer " + _layerName + " completed. Output: " + output.getAbsolutePath());
            }
        }
        catch (IOException e)
        {
            LOGGER.log(Level.SEVERE, "Could not save the scanned map", e);
        }
    }

    /**
     * The repeating task that draws a few columns of the map on each tick.
     */
    private final class ScanTask extends BukkitRunnable
    {
        private final World m_world;
        private final String m_layerName;
        private final int m_yMin;
        private final int m_yMax;
        private final BufferedImage m_image = new BufferedImage(MAX_X - MIN_X, MAX_Z - MIN_Z, BufferedImage.TYPE_INT_RGB);
        private int m_currentX = MIN_X;

        private ScanTask(World _world, String _layerName, int _yMin, int _yMax)
        {
            this.m_world = _world;
            this.m_layerName = _layerName;
            this.m_yMin = _yMin;
            this.m_yMax = _yMax;
        }

        @Override
        public void run()
        {
            long deadline = System.currentTimeMillis() + TICK_BUDGET_MILLIS;
            while (System.currentTimeMillis() < deadline)
            {
                if (m_currentX >= MAX_X)
                {
                    finish();
                    return;
                }
                scanColumn(m_currentX);
                m_currentX++;
            }
        }

        private void scanColumn(int _x)
        {
            for (int z = MIN_Z; z < MAX_Z; z++)
            {
                if (m_world.isChunkGenerated(_x >> 4, z >> 4))
                {
                    m_renderer.drawBlockPixel(m_image, _x, z, m_world, MIN_X, MIN_Z, m_yMax, m_yMin);
                }
            }
        }

        private void finish()
        {
            cancel();
            m_scanning = false;
            Bukkit.getScheduler().runTaskAsynchronously(m_fireland, () -> saveImage(m_image, m_layerName));
        }
    }
}
