package fr.byxis.event;

import static fr.byxis.fireland.utilities.InGameUtilities.debugp;

import fr.byxis.faction.bunker.BunkerClass;
import fr.byxis.fireland.Fireland;
import fr.byxis.player.level.LevelStorage;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.WorldSaveEvent;

public class SaveEvent implements Listener
{

    private static Fireland m_fireland;

    public SaveEvent(Fireland _main)
    {
        if (m_fireland == null)
        {
            SaveEvent.m_fireland = _main;
        }
    }

    public void onDisable()
    {
        saveAllPlayerDatas();
    }

    public static void saveAllPlayerDatas()
    {
        saveAllFactionStorages();
        LevelStorage.saveLevels();
        LevelStorage.savePlayerKillMap();
    }

    private static void saveAllFactionStorages()
    {
        StringBuilder sb = new StringBuilder();
        for (String str : m_fireland.getBunkerManager().getLoadedBunker().keySet())
        {
            sb.append('"').append(str).append('"').append("  ");
        }
        debugp(2, "Values :" + sb);
        for (BunkerClass bk : m_fireland.getBunkerManager().getLoadedBunker().values())
        {
            debugp(2, "Saving storage of bunker " + bk.getName());
            bk.getStorage().saveAllItems();
        }

        for (BunkerClass bk : m_fireland.getBunkerManager().getLoadedBunker().values())
        {
            if (bk.getPlayerInsideSize() <= 0)
            {
                debugp(2, "Suppression of bunker " + bk.getName());
                m_fireland.getBunkerManager().getLoadedBunker().remove(bk.getName());
            }
        }
    }

    @EventHandler
    public void serveurSave(WorldSaveEvent e)
    {
        if (!e.getWorld().getName().equalsIgnoreCase("world"))
            return;
        saveAllPlayerDatas();
    }
}
