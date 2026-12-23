package fr.byxis.fireland;

import java.util.HashMap;
import java.util.UUID;
import org.bukkit.inventory.Inventory;

public class HashMapManager
{
    private HashMap<UUID, String> factionMap;
    private HashMap<String, Inventory> storageFactionMap;
    private HashMap<UUID, String> factionPrefixMap;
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
        this.factionMap = new HashMap<>();
        this.storageFactionMap = new HashMap<>();
        this.factionPrefixMap = new HashMap<>();
        this.isTeleporting = new HashMap<>();
    }

    public HashMap<UUID, String> getFactionMap()
    {
        return factionMap;
    }
    public void setFactionMap(HashMap<UUID, String> h)
    {
        this.factionMap = h;
    }
    public void addFactionMap(UUID uuid, String s)
    {
        this.factionMap.put(uuid, s);
    }

    public void removeFactionMap(UUID uuid)
    {
        this.factionMap.remove(uuid);
    }

    public HashMap<String, Inventory> getStorageFactionMap()
    {
        return storageFactionMap;
    }

    public void addStorageFactionMap(String name, Inventory i)
    {
        this.storageFactionMap.put(name, i);
    }

    public void removeStorageFactionMap(String name)
    {
        this.storageFactionMap.remove(name);
    }

    public void replaceStorageFactionMap(String name, Inventory i)
    {
        this.storageFactionMap.replace(name, i);
    }

    public HashMap<UUID, String> getFactionPrefixMap()
    {
        return factionPrefixMap;
    }

    public void addFactionPrefixMap(UUID uuid, String prefix)
    {
        this.factionPrefixMap.put(uuid, prefix);
    }

    public void removeFactionPrefixMap(UUID uuid)
    {
        this.factionPrefixMap.remove(uuid);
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
