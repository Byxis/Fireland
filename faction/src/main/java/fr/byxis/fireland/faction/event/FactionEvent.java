package fr.byxis.fireland.faction.event;

import fr.byxis.fireland.faction.Faction;
import org.bukkit.event.Event;

/**
 * Something that happened to a faction. It is published on the main thread, after the change.
 */
public abstract class FactionEvent extends Event
{
    private final Faction m_faction;

    /**
     * Create the event.
     *
     * @param _faction the faction
     */
    protected FactionEvent(Faction _faction)
    {
        this.m_faction = _faction;
    }

    /**
     * Get the faction, as it is after the change.
     *
     * @return the faction
     */
    public Faction getFaction()
    {
        return m_faction;
    }
}
