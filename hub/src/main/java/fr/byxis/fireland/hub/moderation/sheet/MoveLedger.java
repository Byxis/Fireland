package fr.byxis.fireland.hub.moderation.sheet;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.ObjIntConsumer;
import java.util.stream.IntStream;
import org.bukkit.inventory.ItemStack;

/**
 * Counts what the moves of a moderator add to a player and remove from them. An item that only goes from a slot of the player to
 * another one counts for nothing, because the ledger is read once the cursor is empty.
 */
class MoveLedger
{
    private final Belongings m_theirs;
    private final Map<ItemStack, Integer> m_changes = new LinkedHashMap<>();

    /**
     * Create an empty ledger.
     *
     * @param _theirs the items of the player
     */
    MoveLedger(Belongings _theirs)
    {
        this.m_theirs = _theirs;
    }

    /**
     * Do a move, and count what it changes for the player. What the player does between two moves does not count.
     *
     * @param _move the move
     */
    void measure(Runnable _move)
    {
        Map<ItemStack, Integer> before = count();
        _move.run();
        count().forEach((item, amount) -> m_changes.merge(item, amount, Integer::sum));
        before.forEach((item, amount) -> m_changes.merge(item, -amount, Integer::sum));
    }

    /**
     * Read the ledger, then empty it.
     *
     * @param _reader receives each item that changed, with the amount added to the player, or a negative amount if they lost it
     */
    void settle(ObjIntConsumer<ItemStack> _reader)
    {
        m_changes.values().removeIf(amount -> amount == 0);
        m_changes.forEach(_reader::accept);
        m_changes.clear();
    }

    private Map<ItemStack, Integer> count()
    {
        Map<ItemStack, Integer> amounts = new LinkedHashMap<>();
        IntStream.range(0, SheetLayout.INVENTORY_SIZE).filter(m_theirs::isReadable).mapToObj(m_theirs::at)
                .filter(item -> !item.isEmpty())
                .forEach(item -> amounts.merge(item.asOne(), item.getAmount(), Integer::sum));
        return amounts;
    }
}
