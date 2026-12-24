package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.message.MessageKey;
import java.util.Locale;

/**
 * A text about a perk.
 *
 * @param perk the perk
 * @param part what the text says
 */
public record PerkText(Perk perk, Part part) implements MessageKey
{
    @Override
    public String path()
    {
        return "faction.perk." + perk.id() + "." + part.name().toLowerCase(Locale.ROOT);
    }

    /**
     * What a text says about a perk.
     */
    public enum Part
    {
        /** Its name. */
        NAME,
        /** What it changes. */
        ABOUT,
        /** How to use it, or what it needs. */
        DETAILS
    }
}
