package fr.byxis.fireland.economy.token;

/**
 * Whether an invoice is final. The names are stored in the database.
 */
public enum InvoiceState
{
    /** The invoice is final. */
    CONFIRMED,
    /** The tokens moved after the last save of the world, so a crash would cancel it. */
    PENDING,
    /** A crash undid what moved the tokens, so they were taken back or given back. */
    CANCELLED
}
