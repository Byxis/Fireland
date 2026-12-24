package fr.byxis.fireland.faction;

/**
 * What a member may do in their faction, from the weakest to the strongest.
 */
public enum Role
{
    /** Deposits money and uses what the faction owns. */
    MEMBER,
    /** Also invites players and kicks the members. */
    MODERATOR,
    /** Decides everything. A faction always has exactly one. */
    LEADER;

    /**
     * Tell whether this role allows what another one allows.
     *
     * @param _role the role that is needed
     * @return true if this role is the same or a stronger one
     */
    public boolean isAtLeast(Role _role)
    {
        return compareTo(_role) >= 0;
    }

    /**
     * Tell whether this role can kick another one.
     *
     * @param _target the role of the player to kick
     * @return true for a moderator against a member, and for the leader against everyone else
     */
    public boolean canKick(Role _target)
    {
        return isAtLeast(MODERATOR) && compareTo(_target) > 0;
    }
}
