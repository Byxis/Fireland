package fr.byxis.fireland.faction.zone;

import fr.byxis.fireland.common.task.Background;
import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.Factions;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Who holds the zones and who teleported to one, in memory and saved with the world. Call every method on the main thread.
 */
public class Zones
{
    private final ZoneRepository m_repository;
    private final Background m_background;
    private final Factions m_factions;
    private final EventPublisher m_events;
    private final Logger m_logger;
    private final Map<String, Ownership> m_owners = new HashMap<>();
    private final Map<HeldZones.Holding, Long> m_seconds = new HashMap<>();
    private final Map<UUID, Instant> m_travels = new HashMap<>();
    private HeldZones m_saved = new HeldZones(Map.of(), Map.of(), Map.of());

    /**
     * Create the list, which is empty until it is loaded.
     *
     * @param _repository reads and writes the owners
     * @param _background runs what uses the database
     * @param _factions   the factions, already loaded
     * @param _events     announces the captures
     * @param _logger     where the failures are written
     */
    public Zones(ZoneRepository _repository, Background _background, Factions _factions, EventPublisher _events,
            Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_factions = _factions;
        this.m_events = _events;
        this.m_logger = _logger;
    }

    /**
     * Read the owners. A faction that no longer exists loses its zones. It blocks, so call it when the server starts.
     *
     * @param _zones the zones of the file. The owner of another one is kept, but it gives nothing
     */
    public void load(ZoneFile _zones)
    {
        m_saved = m_repository.load();
        m_owners.putAll(m_saved.owners());
        m_seconds.putAll(m_saved.seconds());
        m_travels.putAll(m_saved.travels());
        m_owners.values().removeIf(owner -> m_factions.find(owner.faction()).isEmpty());
        m_owners.keySet().stream().filter(id -> _zones.find(id).isEmpty()).forEach(id ->
                m_logger.log(Level.WARNING, "The zone {0} has an owner, but it is not in zones.yml", id));
    }

    /**
     * Get who holds a zone.
     *
     * @param _zone the name of the zone
     * @return the owner, or empty if the zone is free
     */
    public Optional<Ownership> ownerOf(String _zone)
    {
        return Optional.ofNullable(m_owners.get(_zone));
    }

    /**
     * Get how long a faction held a zone in total, until now.
     *
     * @param _zone    the name of the zone
     * @param _faction the number of the faction
     * @param _now     the date
     * @return the duration
     */
    public Duration heldFor(String _zone, int _faction, Instant _now)
    {
        Duration before = Duration.ofSeconds(m_seconds.getOrDefault(new HeldZones.Holding(_zone, _faction), 0L));
        return ownerOf(_zone).filter(owner -> owner.faction() == _faction)
                .map(owner -> before.plus(Duration.between(owner.since(), _now))).orElse(before);
    }

    /**
     * Give a zone to the faction that captured it.
     *
     * @param _zone         the zone
     * @param _faction      the new owner
     * @param _participants the members who took part
     * @param _now          the date
     */
    void capture(Zone _zone, Faction _faction, Set<UUID> _participants, Instant _now)
    {
        Instant now = _now.truncatedTo(ChronoUnit.SECONDS);
        free(_zone.id(), now);
        m_owners.put(_zone.id(), new Ownership(_faction.id(), now, CaptureSchedule.dayOf(now), _participants));
        m_events.publish(new ZoneCapturedEvent(_faction, _zone, _participants));
    }

    /**
     * Remember that the gains of a zone were paid.
     *
     * @param _zone the name of the zone
     * @param _day  the last day that was paid
     */
    void markPaid(String _zone, LocalDate _day)
    {
        m_owners.computeIfPresent(_zone, (id, owner) -> owner.withPaidOn(_day));
    }

    /**
     * Take a zone from its owner, if it has one.
     *
     * @param _zone the name of the zone
     * @param _now  the end of the ownership
     */
    void free(String _zone, Instant _now)
    {
        Ownership owner = m_owners.remove(_zone);
        if (owner != null)
        {
            m_seconds.merge(new HeldZones.Holding(_zone, owner.faction()),
                    Duration.between(owner.since(), _now).toSeconds(), Long::sum);
        }
    }

    /**
     * Forget a zone that the staff deleted.
     *
     * @param _zone the name of the zone
     */
    void forget(String _zone)
    {
        m_owners.remove(_zone);
        m_seconds.keySet().removeIf(holding -> holding.zone().equals(_zone));
    }

    /**
     * Forget a faction that no longer exists, and free its zones.
     *
     * @param _faction the number of the faction
     */
    void forget(int _faction)
    {
        m_owners.values().removeIf(owner -> owner.faction() == _faction);
        m_seconds.keySet().removeIf(holding -> holding.faction() == _faction);
    }

    /**
     * Remember that a player arrived in a zone with the teleport.
     *
     * @param _player the player
     * @param _now    the date
     */
    void recordTravel(UUID _player, Instant _now)
    {
        m_travels.put(_player, _now.truncatedTo(ChronoUnit.SECONDS));
    }

    /**
     * Get when a player last arrived in a zone with the teleport. The older arrivals of everybody are forgotten.
     *
     * @param _player the player
     * @param _after  the date after which an arrival still matters
     * @return the date, or empty if the player did not teleport since then
     */
    Optional<Instant> lastTravelOf(UUID _player, Instant _after)
    {
        m_travels.values().removeIf(arrival -> !arrival.isAfter(_after));
        return Optional.ofNullable(m_travels.get(_player));
    }

    /**
     * Save what changed. The work is done off the main thread.
     */
    public void save()
    {
        HeldZones zones = new HeldZones(m_owners, m_seconds, m_travels);
        if (!zones.equals(m_saved))
        {
            m_background.run(() -> m_repository.save(zones), () -> m_saved = zones,
                    () -> m_logger.log(Level.SEVERE, "The owners of the zones are not saved yet: {0}",
                            List.copyOf(zones.owners().keySet())));
        }
    }
}
