package fr.byxis.fireland.faction;

import fr.byxis.fireland.core.message.MessageKey;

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
        return "faction.perk." + perk.id() + (part == Part.NAME ? ".name" : ".about");
    }

    /**
     * What a text says about a perk.
     */
    public enum Part
    {
        /** Its name. */
        NAME,
        /** What it changes. */
        ABOUT
    }
}
