package fr.byxis.fireland;

import java.util.HashMap;
import java.util.UUID;

public class HashMapManager
{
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
