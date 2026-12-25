package fr.byxis.fireland.world.stash;

import fr.byxis.fireland.common.task.Background;
import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.bukkit.Location;

/**
 * Every stash that nobody dug yet. They are saved at the same moment as the inventories, so a crash never gives a stash
 * twice. Call every method on the main thread.
 */
public class Stashes
{
    private final StashRepository m_repository;
    private final Background m_background;
    private final Duration m_oldAge;
    private final InstantSource m_clock;
    private final Map<StashPlace, Instant> m_places = new HashMap<>();
    private boolean m_isChanged;

    /**
     * Create the stashes, without reading them.
     *
     * @param _repository the stored stashes
     * @param _background uses the database off the main thread
     * @param _oldAge     from when a stash hides something better
     * @param _clock      the current time
     */
    public Stashes(StashRepository _repository, Background _background, Duration _oldAge, InstantSource _clock)
    {
        this.m_repository = _repository;
        this.m_background = _background;
        this.m_oldAge = _oldAge;
        this.m_clock = _clock;
    }

    /**
     * Read every stash. Call it once, when the plugin starts.
     */
    public void load()
    {
        m_places.putAll(m_repository.findAll());
    }

    /**
     * Get every stash.
     *
     * @return a copy of their places
     */
    public Set<StashPlace> all()
    {
        return Set.copyOf(m_places.keySet());
    }

    /**
     * Count the stashes of a world.
     *
     * @param _world the name of the world
     * @return how many there are
     */
    public long countIn(String _world)
    {
        return m_places.keySet().stream().filter(place -> place.world().equals(_world)).count();
    }

    /**
     * Tell if a stash is still there.
     *
     * @param _place its place
     * @return false if somebody dug it
     */
    public boolean contains(StashPlace _place)
    {
        return m_places.containsKey(_place);
    }

    /**
     * Tell if nobody dug a stash for a long time.
     *
     * @param _place its place
     * @return whether it hides something better
     */
    public boolean isOld(StashPlace _place)
    {
        Instant buried = m_places.get(_place);
        return buried != null && !m_clock.instant().isBefore(buried.plus(m_oldAge));
    }

    /**
     * Forget the stashes that nobody found. The change is saved with the world.
     *
     * @param _lifetime how long a stash exists
     */
    public void removeOlderThan(Duration _lifetime)
    {
        Instant limit = m_clock.instant().minus(_lifetime);
        m_isChanged |= m_places.values().removeIf(buried -> !buried.isAfter(limit));
    }

    /**
     * Find the stash that a player clicks on.
     *
     * @param _clicked the place of the clicked block
     * @return the nearest stash in reach, or empty if there is none
     */
    public Optional<StashPlace> clickedFrom(StashPlace _clicked)
    {
        return m_places.keySet().stream().filter(place -> place.isReachedFrom(_clicked))
                .min(Comparator.comparingDouble(place -> place.distanceTo(_clicked.x(), _clicked.z())));
    }

    /**
     * Find the nearest stash in the same world.
     *
     * @param _location where to search from
     * @return the stash, or empty if the world has none
     */
    public Optional<StashPlace> nearestTo(Location _location)
    {
        return m_places.keySet().stream()
                .filter(place -> place.world().equals(_location.getWorld().getName()))
                .min(Comparator.comparingDouble(place -> place.distanceTo(_location.getX(), _location.getZ())));
    }

    /**
     * Add a stash. It is saved with the world.
     *
     * @param _place its place
     */
    public void add(StashPlace _place)
    {
        m_isChanged |= m_places.putIfAbsent(_place, m_clock.instant()) == null;
    }

    /**
     * Forget a stash that somebody dug. The change is saved with the world.
     *
     * @param _place its place
     */
    public void remove(StashPlace _place)
    {
        m_isChanged |= m_places.remove(_place) != null;
    }

    /**
     * Save the stashes as they are now, if they changed. The next save tries again after a failure.
     */
    public void save()
    {
        if (m_isChanged)
        {
            m_isChanged = false;
            Map<StashPlace, Instant> places = Map.copyOf(m_places);
            m_background.run(() -> m_repository.replaceAll(places), () ->
            {
            }, () -> m_isChanged = true);
        }
    }
}
