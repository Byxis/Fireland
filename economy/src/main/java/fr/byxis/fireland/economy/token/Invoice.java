package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.economy.Reason;
import java.time.Instant;
import java.util.UUID;
import org.jetbrains.annotations.Nullable;

/**
 * The written proof that the tokens of a player changed.
 *
 * @param number       its number
 * @param player       the player
 * @param amount       the tokens, negative if they were taken
 * @param balanceAfter the balance after the change, or null on an invoice written before the version 6
 * @param reason       why the tokens moved
 * @param detail       what they were for
 * @param author       the member of the staff who asked for it, or null
 * @param createdAt    when the tokens moved
 * @param state        whether the invoice is final
 */
public record Invoice(long number, UUID player, int amount, @Nullable Integer balanceAfter, Reason reason,
        String detail, @Nullable UUID author, Instant createdAt, InvoiceState state)
{
}
