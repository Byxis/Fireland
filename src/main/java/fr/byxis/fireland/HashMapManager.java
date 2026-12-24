package fr.byxis.fireland;

import fr.byxis.player.discretion.DiscretionClass;
import java.util.HashMap;
import java.util.UUID;

public class HashMapManager
{
    private static HashMap<UUID, DiscretionClass> discretionMap;
    private HashMap<UUID, Boolean> isTeleporting;
    private static Fireland main;

    public HashMapManager(Fireland _main)
    {
        if (HashMapManager.main == null)
            HashMapManager.main = _main;
        init();
    }

    public void init()
    {
        this.isTeleporting = new HashMap<>();

        if (HashMapManager.discretionMap == null)
            HashMapManager.discretionMap = new HashMap<>();
    }

    public static HashMap<UUID, DiscretionClass> getDiscretionMap()
    {
        return discretionMap;
    }

    public static void addDiscretionMap(UUID uuid)
    {
        discretionMap.put(uuid, new DiscretionClass());
    }

    public void removeDiscretionMap(UUID uuid)
    {
        this.discretionMap.remove(uuid, new DiscretionClass());
    }

    public void replaceDiscretionMap(UUID uuid, DiscretionClass discretion)
    {
        this.discretionMap.replace(uuid, discretion);
    }

    public boolean isTeleporting(UUID uuid)
    {
        if (isTeleporting.containsKey(uuid))
        {
            return isTeleporting.get(uuid);
        }
        return false;
    }

    public void addTeleporting(UUID uuid)
    {
        if (isTeleporting.containsKey(uuid))
        {
            isTeleporting.replace(uuid, true);
        }
        else
        {
            isTeleporting.put(uuid, true);
        }
    }

    public void removeTeleporting(UUID uuid)
    {
        if (isTeleporting.containsKey(uuid))
        {
            isTeleporting.replace(uuid, false);
        }
        else
        {
            isTeleporting.put(uuid, false);
        }
    }
}
