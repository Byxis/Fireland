package fr.byxis.fireland.link;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.survival.SurvivalModule;
import fr.byxis.fireland.world.WorldModule;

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
     * @param _survival    the players in combat
     * @param _world       the blood moon and the respawn points
     * @return the links
     */
    public static NestLinks create(Protections _protections, Factions _factions, Levels _levels, SurvivalModule _survival,
            WorldModule _world)
    {
        return new NestLinks(_protections, _factions::membersOf, _levels::levelOf,
                player -> _survival.isInCombat(player.getUniqueId()), _world::isBloodMoon, _world::respawnPointOf,
                _levels::addExperience);
    }
}
