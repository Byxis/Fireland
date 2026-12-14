package fr.byxis.fireland.common.message;

import java.math.BigDecimal;
import java.math.RoundingMode;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Values to insert in a text.
 */
public final class Placeholders
{
    private static final int CENTS = 2;

    private Placeholders()
    {
    }

    /**
     * Insert a whole number.
     *
     * @param _name  the name of the placeholder
     * @param _value the number
     * @return the placeholder
     */
    public static TagResolver number(String _name, long _value)
    {
        return Placeholder.unparsed(_name, Long.toString(_value));
    }

    /**
     * Insert an amount of money, with its cents only if there are some.
     *
     * @param _name   the name of the placeholder
     * @param _amount the amount
     * @return the placeholder
     */
    public static TagResolver money(String _name, BigDecimal _amount)
    {
        return Placeholder.unparsed(_name,
                _amount.setScale(CENTS, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString());
    }
}
