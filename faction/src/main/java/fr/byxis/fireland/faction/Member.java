package fr.byxis.fireland.faction;

import java.time.Instant;

/**
 * The place of a player in their faction.
 *
 * @param role  what the player may do
 * @param since when the player joined
 */
public record Member(Role role, Instant since)
{
    /**
     * Give another role to this member.
     *
     * @param _role the new role
     * @return the changed member
     */
    public Member withRole(Role _role)
    {
        return new Member(_role, since);
    }
}
