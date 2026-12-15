package fr.byxis.fireland.progression.player;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/**
 * Who a player killed during a day, so the same victim counts once a day.
 *
 * @param date    the day
 * @param players the victims
 */
public record Victims(LocalDate date, Set<UUID> players)
{
    /** A player who never killed another one. */
    public static final Victims NONE = new Victims(LocalDate.EPOCH, Set.of());

    /**
     * Create victims that cannot change.
     */
    public Victims
    {
        players = Set.copyOf(players);
    }

    /**
     * Tell if a victim already counted.
     *
     * @param _today  the day
     * @param _victim the victim
     * @return whether this player was killed today
     */
    public boolean contains(LocalDate _today, UUID _victim)
    {
        return date.equals(_today) && players.contains(_victim);
    }

    /**
     * Add a victim, and forget the ones of an older day.
     *
     * @param _today  the day
     * @param _victim the victim
     * @return the new victims
     */
    public Victims add(LocalDate _today, UUID _victim)
    {
        Set<UUID> victims = new HashSet<>(date.equals(_today) ? players : Set.of());
        victims.add(_victim);
        return new Victims(_today, victims);
    }
}
