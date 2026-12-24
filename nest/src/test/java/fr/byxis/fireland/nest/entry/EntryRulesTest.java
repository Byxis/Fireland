package fr.byxis.fireland.nest.entry;

import static org.junit.jupiter.api.Assertions.assertEquals;

import fr.byxis.fireland.nest.TestNests;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.EntryCondition.Audience;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Opening;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EntryRulesTest
{
    private static final Instant WEDNESDAY = Instant.parse("2026-12-23T12:00:00Z");
    private static final UUID LEADER = UUID.randomUUID();
    private static final Set<UUID> FACTION = Set.of(LEADER, UUID.randomUUID());
    private static final Opening ALWAYS = new Opening(Set.of(), null);
    private static final Opening ON_SUNDAY = new Opening(Set.of(DayOfWeek.SUNDAY), null);
    private static final Nest NEST = TestNests.nest("crypte");
    private static final Visitor WELCOME = new Visitor(FACTION, true, false, false, 10, item -> true, null);

    private final EntryRules m_rules = new EntryRules(Duration.ofHours(1));

    private static Nest nest(boolean _isOpen, Opening _opening, EntryCondition... _conditions)
    {
        return TestNests.nest("crypte", _isOpen, _opening, TestNests.REWARD, _conditions);
    }

    private void assertLeader(Refusal _expected, Nest _nest, Visitor _visitor)
    {
        assertEquals(Optional.ofNullable(_expected), m_rules.refuseLeader(_nest, _visitor, WEDNESDAY));
    }

    private void assertGuest(Refusal _expected, Nest _nest, Visitor _visitor)
    {
        assertEquals(Optional.ofNullable(_expected), m_rules.refuseGuest(_nest, _visitor, LEADER, WEDNESDAY));
    }

    private void assertBoth(Refusal _expected, Visitor _visitor)
    {
        assertLeader(_expected, NEST, _visitor);
        assertGuest(_expected, NEST, _visitor);
    }

    @Test
    void acceptsAPlayerWhoFollowsEveryRule()
    {
        assertBoth(null, WELCOME);
    }

    @Test
    void onlyTheLeaderNeedsAnOpenNest()
    {
        assertLeader(Refusal.Reason.CLOSED, nest(false, ALWAYS), WELCOME);
        assertLeader(Refusal.Reason.NOT_TODAY, nest(true, ON_SUNDAY), WELCOME);
        assertGuest(null, nest(true, ON_SUNDAY), WELCOME);
    }

    @Test
    void aPlayerNeedsAFactionAndAGuestTheOneOfTheLeader()
    {
        Visitor alone = new Visitor(Set.of(), true, false, false, 10, item -> true, null);
        Visitor stranger = new Visitor(Set.of(UUID.randomUUID()), true, false, false, 10, item -> true, null);

        assertLeader(Refusal.Reason.NO_FACTION, NEST, alone);
        assertGuest(Refusal.Reason.OTHER_FACTION, NEST, alone);
        assertLeader(null, NEST, stranger);
        assertGuest(Refusal.Reason.OTHER_FACTION, NEST, stranger);
    }

    @Test
    void refusesAPlayerWithoutPermissionInCombatOrAlreadyInside()
    {
        assertBoth(Refusal.Reason.NO_PERMISSION, new Visitor(FACTION, false, false, false, 10, item -> true, null));
        assertBoth(Refusal.Reason.FIGHTING, new Visitor(FACTION, true, true, false, 10, item -> true, null));
        assertBoth(Refusal.Reason.ALREADY_INSIDE, new Visitor(FACTION, true, false, true, 10, item -> true, null));
    }

    @Test
    void aPlayerWaitsAnHourAfterASuccess()
    {
        assertBoth(new Refusal.Waiting(Duration.ofSeconds(1)), succeededAgo(Duration.ofMinutes(60).minusSeconds(1)));
        assertBoth(null, succeededAgo(Duration.ofMinutes(60)));
    }

    @Test
    void theFileOfANestCanChangeTheWait()
    {
        Nest event = nest(true, new Opening(Set.of(), Duration.ofDays(180)));

        assertLeader(new Refusal.Waiting(Duration.ofDays(179)), event, succeededAgo(Duration.ofDays(1)));
    }

    @Test
    void theLevelIsAskedFromTheRightPlayers()
    {
        EntryCondition forLeader = new EntryCondition.Level(11, Audience.LEADER);
        EntryCondition forAll = new EntryCondition.Level(11, Audience.ALL);

        assertLeader(new Refusal.Condition(forLeader), nest(true, ALWAYS, forLeader), WELCOME);
        assertGuest(null, nest(true, ALWAYS, forLeader), WELCOME);
        assertGuest(new Refusal.Condition(forAll), nest(true, ALWAYS, forAll), WELCOME);
        assertLeader(null, nest(true, ALWAYS, new EntryCondition.Level(10, Audience.LEADER)), WELCOME);
    }

    @Test
    void theItemMustBeInTheInventory()
    {
        EntryCondition key = new EntryCondition.Item("latus_bunker_key", Audience.ALL);
        Visitor owner = new Visitor(FACTION, true, false, false, 0, "latus_bunker_key"::equals, null);
        Visitor other = new Visitor(FACTION, true, false, false, 0, "crypt_key"::equals, null);

        assertLeader(null, nest(true, ALWAYS, key), owner);
        assertGuest(new Refusal.Condition(key), nest(true, ALWAYS, key), other);
    }

    private static Visitor succeededAgo(Duration _time)
    {
        return new Visitor(FACTION, true, false, false, 10, item -> true, WEDNESDAY.minus(_time));
    }
}
