package fr.byxis.faction;

import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.menu.FactionMenu;
import fr.byxis.fireland.utilities.InventoryUtilities;
import fr.byxis.player.intendant.menu.MenuZone;
import java.util.List;
import java.util.Optional;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;

/**
 * Links the zones that are not moved yet, which know a faction by its name, to the factions. It goes away with them.
 */
public class FactionLink implements Listener
{
    private static final int ZONES_SLOT = 32;
    private static final String NO_COLOR = ChatColor.GRAY.toString();

    private final Fireland m_main;

    /**
     * Create the link.
     *
     * @param _main the plugin, with its zones
     */
    public FactionLink(Fireland _main)
    {
        this.m_main = _main;
    }

    /**
     * Create the tables of the zones, and drop the ones of the old bunkers.
     *
     * @param _runner the runner of the database scripts
     */
    public static void migrate(MigrationRunner _runner)
    {
        _runner.migrate("legacy", List.of("001_create_bunkers_and_zones.sql", "003_drop_bunkers.sql"));
    }

    /**
     * Get the faction of a player.
     *
     * @param _player the player
     * @return the faction, if they have one
     */
    public static Optional<Faction> factionOf(Player _player)
    {
        return Fireland.getFactions().factions().factionOf(_player.getUniqueId());
    }

    /**
     * Get the color of a faction as the old texts write it.
     *
     * @param _name the name of the faction
     * @return the color, gray if there is no such faction
     */
    public static String colorOf(String _name)
    {
        return Fireland.getFactions().factions().findByName(_name).map(FactionLink::colorOf).orElse(NO_COLOR);
    }

    private static String colorOf(Faction _faction)
    {
        return ChatColor.valueOf(_faction.color().name()).toString();
    }

    /**
     * Add the zones to the menu of the factions.
     *
     * @param _menu the menu
     */
    public void addButtons(FactionMenu _menu)
    {
        _menu.addButton(ZONES_SLOT, (player, faction) -> new MenuButton(InventoryUtilities.setItemMetaLore(
                Material.GRASS_BLOCK, "§aZones", (short) 0, List.of("§8Consulter vos zones et vous y téléporter.")),
                click -> MenuZone.openZone(m_main, click.player())));
    }

    /**
     * Free the zones of a faction that no longer exists.
     *
     * @param _event the end of the faction
     */
    @EventHandler
    public void onDisbanded(FactionDisbandedEvent _event)
    {
        m_main.getZoneManager().getData().release(_event.getFaction().name());
    }

    /**
     * Follow the new name of a faction.
     *
     * @param _event the change
     */
    @EventHandler
    public void onChanged(FactionChangedEvent _event)
    {
        String before = _event.getBefore().name();
        String after = _event.getFaction().name();
        if (!before.equals(after))
        {
            m_main.getZoneManager().getData().rename(before, after);
        }
    }
}
