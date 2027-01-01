package fr.byxis.fireland.link;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.common.travel.Travels;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.progression.ProgressionModule;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.world.WorldLinks;
import fr.byxis.fireland.world.respawn.Side;
import java.util.OptionalInt;
import java.util.function.ObjDoubleConsumer;
import java.util.function.Predicate;
import org.bukkit.entity.Player;

/**
 * Give the world module the answers of the other modules.
 */
public final class WorldLinkFactory
{
    private static final String COMPASS = "compass";

    private WorldLinkFactory()
    {
    }

    /**
     * Create the links.
     *
     * @param _protections the protected players
     * @param _travels     the players who wait for a teleport
     * @param _progression the levels and the nations of the players
     * @param _items       creates the compass of the new players
     * @param _isInCombat  tells if a player is in combat
     * @param _isInfected  tells if a player is infected
     * @param _noise       brings to a player the monsters that hear them from a distance in blocks
     * @return the links
     */
    public static WorldLinks create(Protections _protections, Travels _travels, ProgressionModule _progression,
                                    ItemCatalog _items, Predicate<Player> _isInCombat, Predicate<Player> _isInfected,
                                    ObjDoubleConsumer<Player> _noise)
    {
        return new WorldLinks(_protections, _travels, player -> sideOf(_progression.nations().nationOf(player)),
                player -> giveCompass(player, _items),
                (player, shop) -> findMissingLevel(_progression.levels(), player, shop),
                _isInCombat, _isInfected, _noise, _progression.levels()::levelOf);
    }

    private static Side sideOf(Nation _nation)
    {
        return switch (_nation)
        {
            case STATE -> Side.STATE;
            case OUTCASTS -> Side.OUTCASTS;
            case NEUTRAL -> Side.NEUTRAL;
        };
    }

    private static void giveCompass(Player _player, ItemCatalog _items)
    {
        _items.create(COMPASS, 1).ifPresent(compass -> _player.getInventory().addItem(compass));
    }

    private static OptionalInt findMissingLevel(Levels _levels, Player _player, String _shop)
    {
        return _levels.opens(_player, _shop) ? OptionalInt.empty() : OptionalInt.of(_levels.levelOfShop(_shop));
    }
}
