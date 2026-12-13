package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.economy.Reason;
import org.jetbrains.annotations.Nullable;

/**
 * What a player wants to pay with tokens.
 *
 * @param price     the price, above zero
 * @param reason    why the player pays
 * @param detail    what the player buys
 * @param operation the name shared by the payments that go on the same invoice, or null for an invoice of its own
 */
public record Purchase(int price, Reason reason, String detail, @Nullable String operation)
{
    /**
     * Check the price.
     */
    public Purchase
    {
        if (price <= 0)
        {
            throw new IllegalArgumentException("A price must be above zero, not " + price);
        }
    }

    /**
     * Describe a purchase that has its own invoice.
     *
     * @param _price  the price, above zero
     * @param _reason why the player pays
     * @param _detail what the player buys
     * @return the purchase
     */
    public static Purchase of(int _price, Reason _reason, String _detail)
    {
        return new Purchase(_price, _reason, _detail, null);
    }

    /**
     * Put this payment on the same invoice as the others of one operation.
     *
     * @param _operation the unique name of the operation
     * @return the purchase, on a shared invoice
     */
    public Purchase groupedAs(String _operation)
    {
        return new Purchase(price, reason, detail, _operation);
    }
}
