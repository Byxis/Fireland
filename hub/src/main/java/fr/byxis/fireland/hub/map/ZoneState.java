package fr.byxis.fireland.hub.map;

import fr.byxis.fireland.hub.HubMessage;

/**
 * The step of a zone, between its creation and the update that brings it to the players.
 */
public enum ZoneState
{
    /** The builders work on it. */
    BUILDING(HubMessage.ZONE_BUILDING),
    /** A reviewer must look at it. */
    SUBMITTED(HubMessage.ZONE_SUBMITTED),
    /** A reviewer gave it back to the builders. */
    REFUSED(HubMessage.ZONE_REFUSED),
    /** It is frozen in a file, for the next update. */
    APPROVED(HubMessage.ZONE_APPROVED);

    private final HubMessage m_title;

    ZoneState(HubMessage _title)
    {
        this.m_title = _title;
    }

    /**
     * Get the name of the state.
     *
     * @return the text
     */
    public HubMessage title()
    {
        return m_title;
    }

    /**
     * Tell if a reviewer can approve the zone. An approved one can be frozen again, after a last change.
     *
     * @return whether somebody asked for the review
     */
    public boolean isReviewed()
    {
        return this == SUBMITTED || this == APPROVED;
    }
}
