package fr.byxis.faction;

import fr.byxis.faction.bunker.BunkerClass;
import fr.byxis.fireland.Fireland;
import fr.byxis.fireland.core.menu.MenuButton;
import fr.byxis.fireland.core.persistence.MigrationRunner;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import fr.byxis.fireland.faction.menu.FactionMenu;
import fr.byxis.fireland.utilities.InventoryUtilities;
import java.util.List;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.inventory.ItemStack;

/**
 * Links the bunkers, which are not moved yet and know a faction by its name, to the factions. It goes away with them.
 */
public class FactionLink implements Listener
{
    private static final int BUNKER_LEVEL = 5;
    private static final int BUNKER_SLOT = 22;
    private static final String NO_COLOR = ChatColor.GRAY.toString();

    private final Fireland m_main;

    /**
     * Create the link.
     *
     * @param _main the plugin, with its bunkers
     */
    public FactionLink(Fireland _main)
    {
        this.m_main = _main;
    }

    /**
     * Create the tables of the bunkers, and remove the ones of the old zones.
     *
     * @param _runner the runner of the database scripts
     */
    public static void migrate(MigrationRunner _runner)
    {
        _runner.migrate("legacy", List.of("001_create_bunkers_and_zones.sql", "002_drop_zones.sql"));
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
     * Tell whether a player leads their faction.
     *
     * @param _player the player
     * @return true for a leader
     */
    public static boolean isLeader(Player _player)
    {
        return factionOf(_player).filter(faction -> faction.leader().equals(_player.getUniqueId())).isPresent();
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
     * Add the bunker to the menu of the factions.
     *
     * @param _menu the menu
     */
    public void addButtons(FactionMenu _menu)
    {
        _menu.addButton(BUNKER_SLOT, (player, faction) -> bunkerButton(faction));
    }

    private MenuButton bunkerButton(Faction _faction)
    {
        if (_faction.level() < BUNKER_LEVEL)
        {
            return MenuButton.decoration(bunkerIcon(List.of("§cDisponible au niveau de faction " + BUNKER_LEVEL)));
        }
        return new MenuButton(bunkerIcon(List.of()),
                click -> m_main.getBunkerManager().getBunker(_faction.name()).join(click.player()));
    }

    private static ItemStack bunkerIcon(List<String> _lore)
    {
        return InventoryUtilities.setItemMetaLore(Material.STONE, "§7Bunker de faction", (short) 0, _lore);
    }

    /**
     * Bring a player who left their faction out of its bunker.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onMemberLeft(MemberLeftEvent _event)
    {
        Player player = Bukkit.getPlayer(_event.getPlayerId());
        if (player == null)
        {
            return;
        }
        BunkerClass bunker = m_main.getBunkerManager().findBunkerEnteredByPlayer(player.getName());
        if (bunker != null && bunker.getName().equals(_event.getFaction().name()))
        {
            bunker.leave(player);
        }
    }

    /**
     * Remove the bunker of a faction that no longer exists.
     *
     * @param _event the end of the faction
     */
    @EventHandler
    public void onDisbanded(FactionDisbandedEvent _event)
    {
        Faction faction = _event.getFaction();
        if (faction.level() >= BUNKER_LEVEL)
        {
            m_main.getBunkerManager().destroyBunker(faction.name());
        }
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
            m_main.getBunkerManager().renameBunker(before, after);
        }
    }
}
