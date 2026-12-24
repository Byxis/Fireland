package fr.byxis.fireland.world.safezone;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import java.util.Optional;
import org.bukkit.Location;

/**
 * Read the safe zones among the regions of WorldGuard.
 */
public final class WorldGuardZones
{
    private WorldGuardZones()
    {
    }

    /**
     * Get the safe zone of a location. If there are several, the priority of WorldGuard decides.
     *
     * @param _location the location
     * @return the name of the region, or empty outside
     */
    public static Optional<String> at(Location _location)
    {
        ApplicableRegionSet regions = WorldGuard.getInstance().getPlatform().getRegionContainer().createQuery()
                .getApplicableRegions(BukkitAdapter.adapt(_location));
        return regions.getRegions().stream()
                .sorted()
                .map(ProtectedRegion::getId)
                .filter(SafeZones::isSafeZone)
                .findFirst();
    }
}
