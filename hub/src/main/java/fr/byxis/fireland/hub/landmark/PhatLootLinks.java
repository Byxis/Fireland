package fr.byxis.fireland.hub.landmark;

import com.codisimus.plugins.phatloots.PhatLoot;
import com.codisimus.plugins.phatloots.PhatLootChest;
import com.codisimus.plugins.phatloots.PhatLoots;
import java.util.HashSet;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.Material;

/**
 * The chests of PhatLoots. This class needs that plugin.
 */
public class PhatLootLinks implements LootLinks
{
    /** What PhatLoots writes between the world and each coordinate of a chest. */
    private static final String SEPARATOR = "'";
    private static final int X = 1;
    private static final int Y = 2;
    private static final int Z = 3;

    private final Logger m_logger;

    /**
     * Create the access.
     *
     * @param _logger where a missing table is written
     */
    public PhatLootLinks(Logger _logger)
    {
        this.m_logger = _logger;
    }

    /**
     * PhatLoots keeps an empty place for a chest whose world is not loaded yet. The next save of the table would then fail, and
     * lose every chest of its file.
     */
    @Override
    public void findForgotten()
    {
        for (PhatLoot table : PhatLoots.getPhatLoots())
        {
            if (table.getChests().contains(null))
            {
                table.removeChest((PhatLootChest) null);
                table.loadChests();
                table.removeChest((PhatLootChest) null);
            }
        }
    }

    @Override
    public Set<LootLink> in(String _world)
    {
        Set<LootLink> links = new HashSet<>();
        for (PhatLoot table : PhatLoots.getPhatLoots())
        {
            for (PhatLootChest chest : table.getChests())
            {
                String[] place = chest.toString().split(SEPARATOR);
                if (place[0].equals(_world))
                {
                    links.add(new LootLink(Integer.parseInt(place[X]), Integer.parseInt(place[Y]), Integer.parseInt(place[Z]),
                            table.getName()));
                }
            }
        }
        return links;
    }

    @Override
    public void change(String _world, Set<LootLink> _added, Set<LootLink> _removed)
    {
        Set<PhatLoot> changed = new HashSet<>();
        forEach(_world, _removed, changed, PhatLoot::removeChest);
        forEach(_world, _added, changed, PhatLoot::addChest);
        changed.forEach(PhatLoot::saveChests);
    }

    private void forEach(String _world, Set<LootLink> _links, Set<PhatLoot> _changed, BiConsumer<PhatLoot, PhatLootChest> _action)
    {
        for (LootLink link : _links)
        {
            PhatLoot table = PhatLoots.getPhatLoot(link.table());
            if (table == null)
            {
                m_logger.log(Level.WARNING, "The loot table {0} does not exist any more, so a chest stays without it", link);
            }
            else
            {
                _action.accept(table, PhatLootChest.getChest(_world, link.x(), link.y(), link.z()));
                _changed.add(table);
            }
        }
    }

    @Override
    public boolean isLinkable(Material _block)
    {
        return PhatLoots.types.containsKey(_block);
    }
}
