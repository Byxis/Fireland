package fr.byxis.fireland.faction;

import fr.byxis.fireland.common.task.Background;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Stream;

/**
 * Every faction, in memory and saved with the world. The factions can be read from any thread, but they change only on the
 * main thread.
 */
public class Factions
{
    private final FactionRepository m_repository;
    private final Background m_background;
    private final Logger m_logger;
    private final Map<Integer, Faction> m_byId = new ConcurrentHashMap<>();
    private final Map<String, Integer> m_byName = new ConcurrentHashMap<>();
    private final Map<UUID, Integer> m_byPlayer = new ConcurrentHashMap<>();
    private final Map<Integer, Optional<Faction>> m_unsaved = new ConcurrentHashMap<>();
    private final Departures m_departures = new Departures();
    private int m_lastNumber;

    /**
     * Create the list, which is empty until it is loaded.
     *
     * @param _repository reads and writes the factions
     * @param _background runs what uses the database
     * @param _logger     where the failures are written
     */
    public Factions(FactionRepository _repository, Background _background, Logger _logger)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_logger = _logger;
    }

    /**
     * Read every faction. It blocks, so call it when the server starts.
     */
    public void load()
    {
        StoredFactions stored = m_repository.load();
        stored.factions().forEach(this::index);
        m_departures.load(stored.departures());
        m_lastNumber = stored.lastNumber();
    }

    /**
     * Get the faction of a player, connected or not.
     *
     * @param _player the player
     * @return the faction, or empty if the player has none
     */
    public Optional<Faction> factionOf(UUID _player)
    {
        return Optional.ofNullable(m_byPlayer.get(_player)).flatMap(this::find);
    }

    /**
     * Get everyone who is in the same faction as a player.
     *
     * @param _player the player
     * @return the members, with this player, or an empty set if the player has no faction
     */
    public Set<UUID> membersOf(UUID _player)
    {
        return factionOf(_player).map(faction -> faction.members().keySet()).orElse(Set.of());
    }

    /**
     * Tell whether two players cannot hurt each other.
     *
     * @param _first  a player
     * @param _second another player
     * @return true if they are in the same faction and its friendly fire is off
     */
    public boolean areAllies(UUID _first, UUID _second)
    {
        return !_first.equals(_second) && factionOf(_first)
                .filter(faction -> !faction.hasFriendlyFire() && faction.members().containsKey(_second))
                .isPresent();
    }

    /**
     * Tell whether two players are in the same faction, or stopped to be together a short time ago, whoever left.
     *
     * @param _first  a player
     * @param _second another player
     * @param _date   when a separation starts to be recent
     * @return true if they are together, or if one left the other after this date
     */
    public boolean wereTogether(UUID _first, UUID _second, Instant _date)
    {
        return membersOf(_first).contains(_second) || hasLeft(_first, _second, _date) || hasLeft(_second, _first, _date);
    }

    /**
     * Find a faction from its number.
     *
     * @param _id the number
     * @return the faction, or empty if it does not exist any more
     */
    public Optional<Faction> find(int _id)
    {
        return Optional.ofNullable(m_byId.get(_id));
    }

    /**
     * Find a faction from its name. The capitals and the accents do not matter.
     *
     * @param _name the name
     * @return the faction, or empty if there is none
     */
    public Optional<Faction> findByName(String _name)
    {
        return Optional.ofNullable(m_byName.get(FactionName.keyOf(_name))).flatMap(this::find);
    }

    /**
     * Get every faction.
     *
     * @return the factions, in no order
     */
    public Collection<Faction> all()
    {
        return List.copyOf(m_byId.values());
    }

    /**
     * Check a name before it is given to a faction.
     *
     * @param _name the name
     * @return why it is refused, or empty if it can be used
     */
    Optional<Refusal> refuseName(String _name)
    {
        if (FactionName.parse(_name).isEmpty())
        {
            return Optional.of(Refusal.NAME_INVALID);
        }
        return findByName(_name).map(faction -> Refusal.NAME_TAKEN);
    }

    /**
     * Get the number of the next faction. A number is never used twice.
     *
     * @return the number
     */
    int nextNumber()
    {
        m_lastNumber++;
        return m_lastNumber;
    }

    /**
     * Add a faction, or replace the one that has the same number.
     *
     * @param _faction the faction
     */
    void put(Faction _faction)
    {
        find(_faction.id()).ifPresent(old -> forget(old, _faction));
        index(_faction);
        m_unsaved.put(_faction.id(), Optional.of(_faction));
    }

    /**
     * Remove a faction.
     *
     * @param _faction the faction
     */
    void remove(Faction _faction)
    {
        m_byId.remove(_faction.id());
        m_byName.remove(FactionName.keyOf(_faction.name()));
        _faction.members().keySet().forEach(player -> m_byPlayer.remove(player, _faction.id()));
        m_unsaved.put(_faction.id(), Optional.empty());
    }

    /**
     * Remember that a player is no longer in a faction.
     *
     * @param _departure the departure
     */
    void addDeparture(Departure _departure)
    {
        m_departures.add(_departure);
    }

    /**
     * Get the factions that a player lost while they were away, only once.
     *
     * @param _player the player
     * @return the departures that the player does not know yet
     */
    public List<Departure> takeUnreadDepartures(UUID _player)
    {
        return m_departures.takeUnread(_player);
    }

    private boolean hasLeft(UUID _player, UUID _other, Instant _date)
    {
        List<Departure> others = m_departures.of(_other, _date);
        return m_departures.of(_player, _date).stream().anyMatch(departure -> find(departure.faction())
                .map(faction -> faction.members().get(_other))
                .filter(member -> !member.since().isAfter(departure.date())).isPresent()
                || others.stream().anyMatch(other -> other.faction() == departure.faction()));
    }

    /**
     * Save everything that changed. The work is done off the main thread.
     */
    public void saveAll()
    {
        write(new FactionChanges(Map.copyOf(m_unsaved), m_departures.unsaved()));
    }

    /**
     * Save the faction of a player who leaves the server, and the ones its members come from. Without them, a player could be
     * stored in the new faction, and the old one would have no leader. The work is done off the main thread.
     *
     * @param _player the player
     */
    public void save(UUID _player)
    {
        Set<UUID> players = new HashSet<>(membersOf(_player));
        players.add(_player);
        List<Departure> departures = departuresOf(players);
        Map<Integer, Optional<Faction>> factions = new HashMap<>();
        Stream.concat(Stream.ofNullable(m_byPlayer.get(_player)), departures.stream().map(Departure::faction))
                .forEach(id -> Optional.ofNullable(m_unsaved.get(id)).ifPresent(faction -> factions.put(id, faction)));
        write(new FactionChanges(factions, departures));
    }

    private List<Departure> departuresOf(Set<UUID> _players)
    {
        List<Departure> departures = m_departures.unsaved().stream()
                .filter(departure -> _players.contains(departure.player())).toList();
        Set<UUID> players = new HashSet<>(_players);
        departures.forEach(departure -> find(departure.faction())
                .ifPresent(faction -> players.addAll(faction.members().keySet())));
        return players.size() == _players.size() ? departures : departuresOf(players);
    }

    /**
     * Count the factions that are not in the database yet.
     *
     * @return the number of factions
     */
    public int countUnsaved()
    {
        return m_unsaved.size();
    }

    private void write(FactionChanges _changes)
    {
        if (!_changes.isEmpty())
        {
            m_background.run(() -> m_repository.save(_changes), () -> markSaved(_changes),
                    () -> m_logger.log(Level.SEVERE, "{0} factions are not saved yet", _changes.factions().size()));
        }
    }

    private void markSaved(FactionChanges _changes)
    {
        _changes.factions().forEach(m_unsaved::remove);
        m_departures.markSaved(_changes.departures());
    }

    private void index(Faction _faction)
    {
        m_byId.put(_faction.id(), _faction);
        m_byName.put(FactionName.keyOf(_faction.name()), _faction.id());
        _faction.members().keySet().forEach(player -> m_byPlayer.put(player, _faction.id()));
    }

    private void forget(Faction _old, Faction _new)
    {
        m_byName.remove(FactionName.keyOf(_old.name()));
        _old.members().keySet().stream().filter(player -> !_new.members().containsKey(player))
                .forEach(player -> m_byPlayer.remove(player, _old.id()));
    }
}
