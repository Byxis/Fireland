package fr.byxis.fireland.items.loot;

import java.util.stream.Stream;

/**
 * What a player can find in one kind of loot. This separates the conversion from PhatLoots, which only loads on a real
 * server.
 */
interface LootTable
{
    /**
     * Get the place of every item, also the ones inside a group.
     *
     * @return the places
     */
    Stream<LootSlot> slots();

    /**
     * Write the table in its file.
     */
    void save();
}
