package fr.byxis.fireland.link;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.world.WorldModule;
import fr.byxis.player.pvpmanager.PvPManager;

/**
 * Give the nests the answers of the factions, of the levels, of the fights and of the world.
 */
public final class NestLinkFactory
{
    private NestLinkFactory()
    {
    }

    /**
     * Create the links.
     *
     * @param _protections the protected players
     * @param _factions    the factions
     * @param _levels      the levels of the players
     * @param _world       the blood moon and the respawn points
     * @return the links
     */
    public static NestLinks create(Protections _protections, Factions _factions, Levels _levels, WorldModule _world)
    {
        return new NestLinks(_protections, _factions::membersOf, _levels::levelOf, PvPManager::isOnTimer, _world::isBloodMoon,
                _world::respawnPointOf, _levels::addExperience);
    }
}
