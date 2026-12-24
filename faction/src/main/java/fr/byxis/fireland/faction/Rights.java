package fr.byxis.fireland.faction;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;

/**
 * Checks what the role of a player allows.
 */
class Rights
{
    private final Factions m_factions;

    /**
     * Create the check.
     *
     * @param _factions the factions
     */
    Rights(Factions _factions)
    {
        this.m_factions = _factions;
    }

    /**
     * Do something with the faction of a player, if their role allows it.
     *
     * @param _player the player
     * @param _role   the role that is needed
     * @param _action what to do, which can also refuse
     * @return why it is refused, or empty if it is done
     */
    Optional<Refusal> run(UUID _player, Role _role, Function<Faction, Optional<Refusal>> _action)
    {
        Optional<Faction> faction = m_factions.factionOf(_player);
        if (faction.isEmpty())
        {
            return Optional.of(Refusal.NO_FACTION);
        }
        if (!faction.flatMap(found -> found.roleOf(_player)).orElseThrow().isAtLeast(_role))
        {
            return Optional.of(Refusal.NOT_ALLOWED);
        }
        return _action.apply(faction.get());
    }
}
