package fr.byxis.fireland.faction.zone;

/**
 * Something that the players see or hear of a zone. It is called on the main thread.
 */
interface ZoneView
{
    /**
     * Show a zone. It is called each second.
     *
     * @param _state what to show
     */
    void show(ZoneState _state);

    /**
     * Stop to show a zone that the staff deleted.
     *
     * @param _zone the zone
     */
    void remove(Zone _zone);
}
