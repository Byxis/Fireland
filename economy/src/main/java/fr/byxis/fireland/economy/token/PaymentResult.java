package fr.byxis.fireland.economy.token;

/**
 * The answer to a change of tokens.
 */
public sealed interface PaymentResult
{
    /**
     * The tokens moved.
     *
     * @param invoice the proof
     */
    record Paid(Invoice invoice) implements PaymentResult
    {
    }

    /**
     * Nothing moved.
     */
    enum Refused implements PaymentResult
    {
        /** The player does not have enough tokens. */
        NOT_ENOUGH,
        /** The database did not answer. */
        UNAVAILABLE,
        /** The balance already had this value. */
        UNCHANGED
    }
}
