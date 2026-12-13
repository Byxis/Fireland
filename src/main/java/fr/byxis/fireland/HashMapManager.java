package fr.byxis.fireland;

import fr.byxis.player.discretion.DiscretionClass;
import java.util.HashMap;
import java.util.UUID;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;

public class HashMapManager
{
    private HashMap<UUID, String> factionMap;
    private static HashMap<UUID, DiscretionClass> discretionMap;
    private HashMap<String, Inventory> storageFactionMap;
    private HashMap<UUID, String> factionPrefixMap;
    private HashMap<UUID, Boolean> isTeleporting;
    private static HashMap<UUID, Boolean> purify;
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

        if (HashMapManager.discretionMap == null)
            HashMapManager.discretionMap = new HashMap<>();
        if (HashMapManager.purify == null)
            HashMapManager.purify = new HashMap<>();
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

    public static boolean canPurify(Player p)
    {
        UUID uuid = p.getUniqueId();
        if (p.hasPermission("fireland.thirst.1") || p.hasPermission("fireland.thirst.2") || p.hasPermission("fireland.thirst.3"))
        {
            if (!purify.containsKey(uuid))
            {
                purify.put(uuid, true);
            }
            return purify.get(uuid);
        }
        return false;
    }

    public static void setPurify(Player p, boolean b)
    {

        UUID uuid = p.getUniqueId();
        if (purify.containsKey(uuid))
        {
            purify.replace(uuid, b);
        }
        else
        {
            purify.put(uuid, b);
        }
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
