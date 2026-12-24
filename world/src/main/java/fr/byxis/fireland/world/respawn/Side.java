package fr.byxis.fireland.world.respawn;

/**
 * Who owns a place, or the nation of a player.
 */
public enum Side
{
    /** The State. */
    STATE,
    /** The Outcasts. */
    OUTCASTS,
    /** Nobody: a neutral player goes everywhere, and a neutral place is open to everybody. */
    NEUTRAL;

    /**
     * Tell if a player of this side can come back to life in a place of another one.
     *
     * @param _owner the side of the place
     * @return false only for the place of the enemy
     */
    public boolean canEnter(Side _owner)
    {
        return this == NEUTRAL || _owner == NEUTRAL || this == _owner;
    }
}
