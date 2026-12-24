package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.event.FactionEvent;
import java.util.Set;
import java.util.UUID;
import org.bukkit.event.HandlerList;

/**
 * A faction captured a zone.
 */
public class ZoneCapturedEvent extends FactionEvent
{
    private static final HandlerList HANDLERS = new HandlerList();

    private final Zone m_zone;
    private final Set<UUID> m_participants;

    /**
     * Create the event.
     *
     * @param _faction      the new owner
     * @param _zone         the zone
     * @param _participants the members who took part
     */
    public ZoneCapturedEvent(Faction _faction, Zone _zone, Set<UUID> _participants)
    {
        super(_faction);
        this.m_zone = _zone;
        this.m_participants = Set.copyOf(_participants);
    }

    /**
     * Get the zone.
     *
     * @return the zone
     */
    public Zone getZone()
    {
        return m_zone;
    }

    /**
     * Get the members who took part, connected or not.
     *
     * @return the players
     */
    public Set<UUID> getParticipants()
    {
        return m_participants;
    }

    @Override
    public HandlerList getHandlers()
    {
        return HANDLERS;
    }

    /**
     * Get the listeners of this event. The server needs this method.
     *
     * @return the listeners
     */
    public static HandlerList getHandlerList()
    {
        return HANDLERS;
    }
}
