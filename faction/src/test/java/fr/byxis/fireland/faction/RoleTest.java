package fr.byxis.fireland.faction;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RoleTest
{
    @ParameterizedTest
    @CsvSource({"MEMBER, MEMBER, false", "MEMBER, MODERATOR, false", "MEMBER, LEADER, false",
            "MODERATOR, MEMBER, true", "MODERATOR, MODERATOR, false", "MODERATOR, LEADER, false",
            "LEADER, MEMBER, true", "LEADER, MODERATOR, true"})
    void aRoleKicksOnlyTheWeakerOnes(Role _role, Role _target, boolean _isAllowed)
    {
        assertEquals(_isAllowed, _role.canKick(_target));
    }

    @Test
    void aStrongerRoleAllowsWhatAWeakerOneAllows()
    {
        assertTrue(Role.LEADER.isAtLeast(Role.MODERATOR));
        assertTrue(Role.MODERATOR.isAtLeast(Role.MODERATOR));
        assertFalse(Role.MEMBER.isAtLeast(Role.MODERATOR));
    }
}
