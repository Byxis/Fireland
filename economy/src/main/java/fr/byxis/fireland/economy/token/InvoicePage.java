package fr.byxis.fireland.economy.token;

import java.util.List;

/**
 * Some of the invoices of a player.
 *
 * @param balance  the balance of the player now
 * @param invoices the invoices, the newest first
 * @param hasNext  whether older invoices exist
 */
public record InvoicePage(int balance, List<Invoice> invoices, boolean hasNext)
{
    /**
     * Copy the invoices, so the page never changes.
     */
    public InvoicePage
    {
        invoices = List.copyOf(invoices);
    }
}
