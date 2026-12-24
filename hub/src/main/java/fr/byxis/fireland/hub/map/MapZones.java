package fr.byxis.fireland.hub.map;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Every zone of the world of the builders. Two zones never overlap, because the last one published would erase the other. Call
 * every method on the main thread.
 */
public class MapZones
{
    private final ZoneFiles m_files;
    private final SortedMap<String, MapZone> m_zones = new TreeMap<>();

    /**
     * Read the zones.
     *
     * @param _files where they are written
     * @throws IllegalStateException if a file has a mistake
     */
    public MapZones(ZoneFiles _files)
    {
        this.m_files = _files;
        _files.readAll().forEach(zone -> m_zones.put(zone.name(), zone));
    }

    /**
     * Get every zone.
     *
     * @return the zones, by name
     */
    public Collection<MapZone> all()
    {
        return List.copyOf(m_zones.values());
    }

    /**
     * Find a zone.
     *
     * @param _name its name
     * @return the zone, or empty if nobody created it
     */
    public Optional<MapZone> find(String _name)
    {
        return Optional.ofNullable(m_zones.get(_name));
    }

    /**
     * Find the zone of a place.
     *
     * @param _x the place from the west to the east
     * @param _z the place from the north to the south
     * @return the zone, or empty outside any zone
     */
    public Optional<MapZone> at(int _x, int _z)
    {
        return m_zones.values().stream().filter(zone -> zone.area().contains(_x, _z)).findFirst();
    }

    /**
     * Find a zone that prevents another one from having some limits.
     *
     * @param _name the name of the other one, which can overlap itself
     * @param _area the limits it asks for
     * @return the zone already there, or empty if the place is free
     */
    public Optional<MapZone> findOverlap(String _name, Area _area)
    {
        return m_zones.values().stream().filter(zone -> !zone.name().equals(_name) && zone.area().overlaps(_area)).findFirst();
    }

    /**
     * Keep a zone, new or changed. It is written at once.
     *
     * @param _zone the zone
     */
    public void put(MapZone _zone)
    {
        m_files.write(_zone);
        m_zones.put(_zone.name(), _zone);
    }

    /**
     * Forget a zone and its approval. The blocks do not change.
     *
     * @param _name its name
     */
    public void remove(String _name)
    {
        m_files.delete(_name);
        m_zones.remove(_name);
    }
}
