package fr.byxis.fireland.hub.landmark;

import fr.byxis.fireland.hub.HubMessage;

/**
 * What the game puts on the map, beside the blocks.
 */
public enum LandmarkKind
{
    /** Where a player comes back to life, or arrives the first time. */
    ARRIVAL(HubMessage.LANDMARK_ARRIVAL),
    /** Where the helicopter lands. */
    HELIPORT(HubMessage.LANDMARK_HELIPORT),
    /** The blocks that show who holds a capture zone. */
    MAST(HubMessage.LANDMARK_MAST),
    /** Where the trip to a capture zone arrives. */
    CAPTURE_ARRIVAL(HubMessage.LANDMARK_CAPTURE_ARRIVAL),
    /** A note to read. */
    NOTE(HubMessage.LANDMARK_NOTE),
    /** The frame that opens a nest. */
    NEST(HubMessage.LANDMARK_NEST),
    /** The reader of a door. */
    DOOR(HubMessage.LANDMARK_DOOR),
    /** A container with items inside. */
    CONTAINER(HubMessage.LANDMARK_CONTAINER),
    /** A chest linked to a loot table. A reviewer can accept to lose it. */
    LOOT(HubMessage.LANDMARK_LOOT);

    private final HubMessage m_title;

    LandmarkKind(HubMessage _title)
    {
        this.m_title = _title;
    }

    /**
     * Get its name for the builders.
     *
     * @return the text
     */
    public HubMessage title()
    {
        return m_title;
    }

    /**
     * Tell if a reviewer can accept an update that removes it.
     *
     * @return whether the update can go on without it
     */
    public boolean canDisappear()
    {
        return this == LOOT;
    }
}
