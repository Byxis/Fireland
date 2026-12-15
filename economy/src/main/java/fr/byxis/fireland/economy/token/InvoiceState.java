package fr.byxis.fireland.economy.token;

/**
 * Whether an invoice is final. The names are stored in the database.
 */
public enum InvoiceState
{
    /** The invoice is final. */
    CONFIRMED,
    /** The tokens were won after the last save of the world, so a crash would cancel them. */
    PENDING,
    /** A crash undid what gave the tokens, so they were taken back. */
    CANCELLED
}
