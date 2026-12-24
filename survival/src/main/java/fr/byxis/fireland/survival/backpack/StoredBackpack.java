package fr.byxis.fireland.survival.backpack;

import java.util.UUID;

/**
 * A backpack as the database knows it.
 *
 * @param holder the last player who opened it
 * @param items  the items, one for each place, in the binary format of Paper
 */
record StoredBackpack(UUID holder, byte[] items)
{
}
