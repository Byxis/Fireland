package fr.byxis.fireland.link;

import fr.byxis.fireland.common.protection.Protections;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.progression.nation.Nation;
import fr.byxis.fireland.progression.nation.Nations;
import fr.byxis.fireland.world.WorldLinks;
import fr.byxis.fireland.world.respawn.Side;
import org.bukkit.entity.Player;

/**
 * Give the world module the answers of the nations and of the items.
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
     * @param _nations     the nations of the players
     * @param _items       creates the compass of the new players
     * @return the links
     */
    public static WorldLinks create(Protections _protections, Nations _nations, ItemCatalog _items)
    {
        return new WorldLinks(_protections, player -> sideOf(_nations.nationOf(player)),
                player -> giveCompass(player, _items));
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
}
