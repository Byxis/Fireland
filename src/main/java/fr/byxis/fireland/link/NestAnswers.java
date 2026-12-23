package fr.byxis.fireland.link;

import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.nest.NestLinks;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.utilities.PermissionUtilities;
import fr.byxis.player.pvpmanager.PvPManager;
import io.papermc.paper.world.MoonPhase;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

/**
 * Answers what the nests ask about a player and about the world, because they do not know the other modules. The fights, the blood
 * moon and the respawn point come from their own modules once these exist.
 */
public final class NestAnswers
{
    private static final String MAIN_WORLD = "world";
    private static final int NIGHT_START = 12500;
    private static final int NIGHT_END = 23000;

    private NestAnswers()
    {
    }

    /**
     * Link the nests to the other modules.
     *
     * @param _progression the levels and the nations
     * @param _factions    the factions
     * @return the answers
     */
    public static NestLinks create(ProgressionModule _progression, Factions _factions)
    {
        return new NestLinks(_factions::membersOf, _progression.levels()::levelOf, PvPManager::isOnTimer,
                () -> isBloodMoon(mainWorld()), player -> respawnOf(player, _progression.nations()),
                _progression.levels()::addExperience, PermissionUtilities::addPermission);
    }

    /**
     * Tell if the blood moon is up: the night of the full moon.
     *
     * @param _world the main world
     * @return whether it is up
     */
    static boolean isBloodMoon(World _world)
    {
        return _world.getMoonPhase() == MoonPhase.FULL_MOON && _world.getTime() > NIGHT_START
                && _world.getTime() < NIGHT_END;
    }

    private static Location respawnOf(Player _player, Nations _nations)
    {
        return _nations.nationOf(_player) == Nation.OUTCASTS ? new Location(mainWorld(), 341.5, 72, -209.5)
                : new Location(mainWorld(), -447.5, 65, -447.5);
    }

    private static World mainWorld()
    {
        World world = Bukkit.getWorld(MAIN_WORLD);
        if (world == null)
        {
            throw new IllegalStateException("The world " + MAIN_WORLD + " is not loaded");
        }
        return world;
    }
}
