package fr.byxis.fireland.hub.landmark;

import java.util.Set;
import org.bukkit.Material;

/**
 * The chests linked to the loot tables. Call every method on the main thread.
 */
public interface LootLinks
{
    /** What is used without PhatLoots: no chest has any loot. */
    LootLinks NONE = new LootLinks()
    {
        @Override
        public Set<LootLink> in(String _world)
        {
            return Set.of();
        }

        @Override
        public void change(String _world, Set<LootLink> _added, Set<LootLink> _removed)
        {
            if (!_added.isEmpty() || !_removed.isEmpty())
            {
                throw new IllegalStateException("PhatLoots is missing, so the loot of the chests cannot change");
            }
        }

        @Override
        public boolean isLinkable(Material _block)
        {
            return true;
        }
    };

    /**
     * Read again the chests whose world was loaded after the loot tables. Call it once, when every world is loaded. There is
     * nothing to do by default.
     */
    default void findForgotten()
    {
    }

    /**
     * Get the linked chests of a world.
     *
     * @param _world the name of the world
     * @return every link
     */
    Set<LootLink> in(String _world);

    /**
     * Link chests, and forget others. The times of the players stay for the other ones.
     *
     * @param _world   the name of the world
     * @param _added   the new links
     * @param _removed the links to forget
     */
    void change(String _world, Set<LootLink> _added, Set<LootLink> _removed);

    /**
     * Tell if a block can give loot.
     *
     * @param _block the block
     * @return whether it can be linked
     */
    boolean isLinkable(Material _block);
}
