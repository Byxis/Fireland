package fr.byxis.fireland;

import java.io.File;
import java.io.IOException;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class ConfigManager
{

    private final Fireland plugin = Fireland.getPlugin(Fireland.class);

    private FileConfiguration playerDBcfg;
    private File playerDBFile;

    private FileConfiguration factionDBcfg;
    private File factionDBFile;

    public void setup()
    {
        if (!plugin.getDataFolder().exists())
        {
            plugin.getDataFolder().mkdir();
        }

        // ----------------------------- player DB ----------------------------------
        playerDBFile = new File(plugin.getDataFolder(), "playerdb.yml");
        if (!playerDBFile.exists())
        {
            try
            {
                playerDBFile.createNewFile();
                plugin.getLogger().info("playerdb.yml has been created !");
            }
            catch (IOException e)
            {
                System.err.println("/!\\ Could not create playerdb.yml");
            }
        }

        playerDBcfg = YamlConfiguration.loadConfiguration(playerDBFile);
        plugin.getLogger().info("playerdb.yml has been loaded !");
        // ----------------------------- player DB ----------------------------------

        // ----------------------------- Faction DB ----------------------------------
        factionDBFile = new File(plugin.getDataFolder(), "factiondb.yml");
        if (!factionDBFile.exists())
        {
            try
            {
                factionDBFile.createNewFile();
                plugin.getLogger().info("factiondb.yml has been created !");
            }
            catch (IOException e)
            {
                System.err.println("/!\\ Could not create factiondb.yml");
            }
        }

        factionDBcfg = YamlConfiguration.loadConfiguration(factionDBFile);
        plugin.getLogger().info("factiondb.yml has been loaded !");
        // ----------------------------- faction DB ----------------------------------
    }

    public FileConfiguration getPlayerDB()
    {
        return playerDBcfg;
    }

    public void savePlayerDB()
    {
        try
        {
            playerDBcfg.save(playerDBFile);
        }
        catch (IOException e)
        {
            System.err.println("/!\\ Could not save playerdb.yml");
        }
    }

    public void reloadPlayerDB()
    {
        playerDBcfg = YamlConfiguration.loadConfiguration(playerDBFile);
        plugin.getLogger().info("playerdb.yml has been reloaded !");
    }

    public FileConfiguration getFactionDB()
    {
        return factionDBcfg;
    }

    public void saveFactionDB()
    {
        try
        {
            factionDBcfg.save(factionDBFile);
        }
        catch (IOException e)
        {
            System.err.println("/!\\ Could not save factiondb.yml");
        }
    }

    public void reloadFactionDB()
    {
        factionDBcfg = YamlConfiguration.loadConfiguration(factionDBFile);
        plugin.getLogger().info("factiondb.yml has been reloaded !");
    }
}
