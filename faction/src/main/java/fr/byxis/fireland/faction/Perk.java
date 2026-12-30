package fr.byxis.fireland.faction;

import java.util.Arrays;
import java.util.Optional;

/**
 * What the treasury of a faction buys once and for ever.
 */
public enum Perk
{
    /** The members can stop hurting each other. */
    FRIENDLY_FIRE("friendly-fire"),
    /** The members can capture zones. */
    ZONE_CAPTURE("zone-capture"),
    /** The name of the faction is shown in the chat. */
    CHAT_PREFIX("chat-prefix"),
    /** The members can write to each other in a private chat. */
    FACTION_CHAT("faction-chat"),
    /** The members can wear the skins of the factions. */
    SKINS("skins"),
    /** The members see each other's name above the head. */
    NAMES("names"),
    /** The members can teleport to a zone of the faction. */
    ZONE_TELEPORT("zone-teleport");

    private final String m_id;

    Perk(String _id)
    {
        this.m_id = _id;
    }

    /**
     * Get the name used in the files, the commands and the database.
     *
     * @return the name, such as {@code chat-prefix}
     */
    public String id()
    {
        return m_id;
    }

    /**
     * Find a perk from its name.
     *
     * @param _id the name
     * @return the perk, or empty if there is none
     */
    public static Optional<Perk> find(String _id)
    {
        return Arrays.stream(values()).filter(perk -> perk.m_id.equals(_id)).findFirst();
    }
}
