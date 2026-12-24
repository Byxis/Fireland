package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.landmark.LootLink;
import fr.byxis.fireland.hub.landmark.LootLinks;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.bukkit.Material;

/**
 * Loot chests in memory for the tests. Only a chest can be linked. This class contains no test.
 */
class FakeLoot implements LootLinks
{
    private final Map<String, Set<LootLink>> m_links = new HashMap<>();
    private int m_changes;

    int changes()
    {
        return m_changes;
    }

    @Override
    public Set<LootLink> in(String _world)
    {
        return Set.copyOf(m_links.getOrDefault(_world, Set.of()));
    }

    @Override
    public void change(String _world, Set<LootLink> _added, Set<LootLink> _removed)
    {
        Set<LootLink> links = m_links.computeIfAbsent(_world, name -> new HashSet<>());
        links.removeAll(_removed);
        links.addAll(_added);
        m_changes++;
    }

    @Override
    public boolean isLinkable(Material _block)
    {
        return _block == Material.CHEST;
    }
}
