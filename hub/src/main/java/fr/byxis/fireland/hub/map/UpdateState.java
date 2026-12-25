package fr.byxis.fireland.hub.map;

/**
 * What happened to the real map at the start of the server.
 */
public enum UpdateState
{
    /** Nothing was planned. */
    NOTHING,
    /** The map changes now, so the players wait. */
    RUNNING,
    /** The map changed. */
    DONE,
    /** The map is the same as before, because of an error. */
    FAILED,
    /** The map may be half changed, so nobody enters. */
    STUCK;

    /**
     * Tell if the players can enter.
     *
     * @return whether the map is complete
     */
    public boolean isOpen()
    {
        return this != RUNNING && this != STUCK;
    }
}
