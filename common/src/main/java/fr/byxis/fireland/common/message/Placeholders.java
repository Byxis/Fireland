package fr.byxis.fireland.common.message;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;

/**
 * Values to insert in a text.
 */
public final class Placeholders
{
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
}
