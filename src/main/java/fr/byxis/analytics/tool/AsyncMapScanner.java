package fr.byxis.analytics.tool;

import fr.byxis.fireland.Fireland;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.scheduler.BukkitRunnable;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.logging.Logger;

public class AsyncMapScanner
{

    private final Fireland m_fireland;
    private final HeatMapRenderer renderer = new HeatMapRenderer();
    private static volatile boolean s_scanning = false;

    // Config
    private final int m_minX = -5000, m_maxX = 5000;
    private final int m_minZ = -5000, m_maxZ = 5000;

    public AsyncMapScanner(Fireland _fireland)
    {
        this.m_fireland = _fireland;
    }

    /**
     * Scan the world column by column (on the main thread, a few milliseconds per tick)
     * and save the result as map_<layer>.png in the plugin folder.
     *
     * @return false if the scan could not start
     */
    public boolean startScan(String _layerName, int _yMin, int _yMax)
    {
        int width = m_maxX - m_minX;
        int height = m_maxZ - m_minZ;

        BufferedImage image = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        World world = Bukkit.getWorld("world");
        if (world == null || s_scanning)
        {
            Logger.getLogger("Fireland").warning("Cannot start map scan: world missing or a scan is already running.");
            return false;
        }
        s_scanning = true;

        Logger.getLogger("Fireland").info("Starting async map scan for layer: " + _layerName);

        new BukkitRunnable()
        {
            private int m_currentX = m_minX;
            // Temps maximum passé par tick, pour ne pas bloquer le serveur
            private final long m_tickBudgetMillis = 30;

            @Override
            public void run()
            {
                long start = System.currentTimeMillis();

                while (System.currentTimeMillis() - start < m_tickBudgetMillis)
                {
                    if (m_currentX >= m_maxX)
                    {
                        finish();
                        return;
                    }

                    for (int z = m_minZ; z < m_maxZ; z++)
                    {
                        // On ne génère pas les chunks qui n'existent pas encore
                        if (world.isChunkGenerated(m_currentX >> 4, z >> 4))
                        {
                            renderer.drawBlockPixel(image, m_currentX, z, world, m_minX, m_minZ, _yMax, _yMin);
                        }
                    }
                    m_currentX++;
                }
            }

            private void finish()
            {
                this.cancel();
                s_scanning = false;
                new Thread(() ->
                {
                    try
                    {
                        File output = new File(m_fireland.getDataFolder(), "map_" + _layerName + ".png");
                        ImageIO.write(image, "png", output);
                        Logger.getLogger("Fireland").info("Map scan for layer " + _layerName + " completed. Output: " + output.getAbsolutePath());
                    }
                    catch (Exception e)
                    {
                        e.printStackTrace();
                    }
                }).start();
            }
        }.runTaskTimer(m_fireland, 0L, 1L);
        return true;
    }

    public static boolean isScanning()
    {
        return s_scanning;
    }

    public int getMinX()
    {
        return m_minX;
    }

    public int getMinZ()
    {
        return m_minZ;
    }
}