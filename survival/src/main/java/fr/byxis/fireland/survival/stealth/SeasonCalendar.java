package fr.byxis.fireland.survival.stealth;

import org.bukkit.NamespacedKey;
import org.bukkit.persistence.PersistentDataHolder;
import org.bukkit.persistence.PersistentDataType;

/**
 * Keep the current season in the main world, so it is saved with the map that shows it.
 */
public class SeasonCalendar
{
    private static final NamespacedKey KEY = new NamespacedKey("fireland", "season");
    private static final Season AT_FIRST = Season.SUMMER;

    private final PersistentDataHolder m_world;

    /**
     * Create the calendar.
     *
     * @param _world the main world
     */
    public SeasonCalendar(PersistentDataHolder _world)
    {
        this.m_world = _world;
    }

    /**
     * Get the current season.
     *
     * @return summer until the staff chooses another one
     */
    public Season current()
    {
        return Season.of(m_world.getPersistentDataContainer().getOrDefault(KEY, PersistentDataType.STRING, AT_FIRST.id()));
    }

    /**
     * Change the season.
     *
     * @param _season the new season
     */
    public void change(Season _season)
    {
        m_world.getPersistentDataContainer().set(KEY, PersistentDataType.STRING, _season.id());
    }
}
