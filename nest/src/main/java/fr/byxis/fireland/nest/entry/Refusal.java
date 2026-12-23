package fr.byxis.fireland.nest.entry;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.nest.definition.EntryCondition;
import java.time.Duration;
import java.util.Locale;

/**
 * Why a player cannot do something in a nest.
 */
public sealed interface Refusal
{
    /** A refusal that needs no other information. */
    enum Reason implements Refusal, MessageKey
    {
        /** The staff closed the nest. */
        CLOSED,
        /** The nest is not open on this day. */
        NOT_TODAY,
        /** Another group is inside. */
        OCCUPIED,
        /** The player has no faction. */
        NO_FACTION,
        /** The player is not in the faction of the leader. */
        OTHER_FACTION,
        /** The player does not have the permission of this nest. */
        NO_PERMISSION,
        /** The player is in combat. */
        FIGHTING,
        /** The player is already in a group. */
        ALREADY_INSIDE,
        /** The group does not exist any more, or the invitation is old or used. */
        INVITATION_OVER,
        /** The group has no place left. */
        FULL,
        /** The expedition has started. */
        STARTED,
        /** There is no blood moon now. */
        NO_BLOOD_MOON,
        /** This difficulty does not let anyone leave before the end. */
        MUST_STAY;

        @Override
        public String path()
        {
            return "nest.refused." + name().toLowerCase(Locale.ROOT).replace('_', '-');
        }
    }

    /**
     * The player lacks something.
     *
     * @param missing what the nest asks for
     */
    record Condition(EntryCondition missing) implements Refusal
    {
    }

    /**
     * The player succeeded too recently.
     *
     * @param left the time to wait
     */
    record Waiting(Duration left) implements Refusal
    {
    }
}
