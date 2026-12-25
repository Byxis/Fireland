package fr.byxis.fireland.hub.landmark;

import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.common.place.Place;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.faction.DyedMaterial;
import fr.byxis.fireland.faction.zone.Zone;
import fr.byxis.fireland.faction.zone.ZoneModule;
import fr.byxis.fireland.world.SafeZoneSettings;
import fr.byxis.fireland.world.WorldModule;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;

/**
 * The landmarks that the modules know by their place on the real map. Call every method on the main thread.
 */
public class MapLandmarks
{
    private final String m_map;
    private final WorldModule m_world;
    private final ZoneModule m_zones;
    private final LootLinks m_loot;

    /**
     * Create the list.
     *
     * @param _map   the name of the real map
     * @param _world knows the arrivals and the notes
     * @param _zones knows the capture zones
     * @param _loot  knows the loot chests
     */
    public MapLandmarks(String _map, WorldModule _world, ZoneModule _zones, LootLinks _loot)
    {
        this.m_map = _map;
        this.m_world = _world;
        this.m_zones = _zones;
        this.m_loot = _loot;
    }

    /**
     * Get every landmark.
     *
     * @return the landmarks of the whole map
     */
    public Stream<Landmark> all()
    {
        return Stream.of(arrivals(), destinations(), notes(), captureZones(), lootOf(m_loot.in(m_map))).flatMap(found -> found);
    }

    private Stream<Landmark> arrivals()
    {
        SafeZoneSettings places = m_world.safeZones();
        return Stream.of(
                places.arrivals().entrySet().stream().map(zone ->
                        arrival(LandmarkKind.ARRIVAL, zone.getKey(), zone.getValue().place())),
                places.bases().entrySet().stream().map(base ->
                        arrival(LandmarkKind.ARRIVAL, base.getKey().name().toLowerCase(Locale.ROOT), base.getValue())),
                Stream.of(arrival(LandmarkKind.ARRIVAL, "tutorial", places.firstJoin())))
                .flatMap(found -> found).flatMap(Optional::stream);
    }

    private Stream<Landmark> destinations()
    {
        return m_world.heliport().destinations().stream().map(destination ->
                arrival(LandmarkKind.HELIPORT, destination.names().get(Language.FRENCH), destination.place()))
                .flatMap(Optional::stream);
    }

    private Optional<Landmark> arrival(LandmarkKind _kind, String _name, Place _place)
    {
        return _place.world().equals(m_map) ? _place.find().map(place -> standing(_kind, _name, place)) : Optional.empty();
    }

    private static Landmark standing(LandmarkKind _kind, String _name, Location _place)
    {
        return new Landmark(_kind, _name, _place.getBlockX(), _place.getBlockY(), _place.getBlockZ(),
                new Standing(_place, Standing.Shapes.GAME));
    }

    private Stream<Landmark> notes()
    {
        return m_world.notes().places().stream().filter(note -> note.world().equals(m_map)).map(note ->
                new Landmark(LandmarkKind.NOTE, "", note.x(), note.y(), note.z(),
                        ChunkLandmarks.sameBlock(note.x(), note.y(), note.z(), Material.SMALL_AMETHYST_BUD)));
    }

    private Stream<Landmark> captureZones()
    {
        return m_zones.zones().stream().filter(zone -> zone.center().world().equals(m_map)).flatMap(zone -> Stream.concat(
                Stream.of(new Landmark(LandmarkKind.MAST, zone.name(), zone.center().x(), zone.center().y(), zone.center().z(),
                        blocks -> hasMast(zone, blocks))),
                zone.arrival().flatMap(BlockPlace::location)
                        .map(place -> standing(LandmarkKind.CAPTURE_ARRIVAL, zone.name(), place)).stream()));
    }

    private boolean hasMast(Zone _zone, Blocks _blocks)
    {
        return m_zones.mastOf(_zone).stream().allMatch(block -> Stream.of(DyedMaterial.values())
                .filter(kind -> kind.matches(block.getType()))
                .allMatch(kind -> kind.matches(_blocks.at(block.getX(), block.getY(), block.getZ()).getMaterial())));
    }

    /**
     * Get the blocks that show who holds the capture zones. No update changes them.
     *
     * @param _isWanted tells if a zone matters, from the block of its center
     * @return the blocks of the real map
     */
    public Set<Block> masts(Predicate<BlockPlace> _isWanted)
    {
        return m_zones.zones().stream().filter(zone -> zone.center().world().equals(m_map) && _isWanted.test(zone.center()))
                .flatMap(zone -> m_zones.mastOf(zone).stream()).collect(Collectors.toSet());
    }

    /**
     * Turn linked chests into landmarks.
     *
     * @param _links the links
     * @return one landmark for each chest, with the names of its tables
     */
    Stream<Landmark> lootOf(Set<LootLink> _links)
    {
        Map<LootLink, String> tables = _links.stream().collect(Collectors.toMap(
                link -> new LootLink(link.x(), link.y(), link.z(), ""), LootLink::table, (one, other) -> one + ", " + other));
        return tables.entrySet().stream().map(chest ->
        {
            LootLink place = chest.getKey();
            return new Landmark(LandmarkKind.LOOT, chest.getValue(), place.x(), place.y(), place.z(),
                    blocks -> m_loot.isLinkable(blocks.at(place.x(), place.y(), place.z()).getMaterial()));
        });
    }
}
