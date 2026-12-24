package fr.byxis.fireland.economy.booster;

import java.util.UUID;

/**
 * A payment without booster, because the server crashed between the two.
 *
 * @param player  who paid
 * @param tokens  how many tokens were paid
 * @param invoice the number of the invoice
 */
public record LostPayment(UUID player, int tokens, long invoice)
{
}
