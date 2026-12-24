package fr.byxis.fireland.faction.bunker.listener;

import fr.byxis.fireland.faction.bunker.Machine;
import fr.byxis.fireland.faction.bunker.Visits;
import fr.byxis.fireland.faction.bunker.menu.BunkerMenu;
import fr.byxis.fireland.faction.bunker.menu.ChestMenu;
import fr.byxis.fireland.faction.bunker.menu.MachineMenu;
import java.util.Optional;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Open the menus of a bunker when a player clicks on its blocks.
 */
public class BunkerBlocks implements Listener
{
    private static final Material PANEL = Material.DEAD_HORN_CORAL_WALL_FAN;

    private final Visits m_visits;
    private final BunkerMenu m_menu;
    private final MachineMenu m_machines;
    private final ChestMenu m_chests;

    /**
     * Create the listener.
     *
     * @param _visits   who is inside
     * @param _menu     the menu of a bunker
     * @param _machines the menu of a machine
     * @param _chests   the menu of the chests
     */
    public BunkerBlocks(Visits _visits, BunkerMenu _menu, MachineMenu _machines, ChestMenu _chests)
    {
        this.m_visits = _visits;
        this.m_menu = _menu;
        this.m_machines = _machines;
        this.m_chests = _chests;
    }

    /**
     * Open a menu instead of the block. It also works where another plugin forbids to use the blocks.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEvent _event)
    {
        Player player = _event.getPlayer();
        if (_event.getAction() != Action.RIGHT_CLICK_BLOCK || m_visits.visitOf(player).isEmpty())
        {
            return;
        }
        Material block = _event.getClickedBlock().getType();
        Optional<Machine> machine = Machine.of(block);
        if (machine.isEmpty() && block != PANEL && block != Material.CHEST)
        {
            return;
        }
        _event.setCancelled(true);
        if (_event.getHand() != EquipmentSlot.HAND)
        {
            return;
        }
        if (machine.isPresent())
        {
            m_machines.open(player, machine.get());
        }
        else if (block == PANEL)
        {
            m_menu.open(player);
        }
        else
        {
            m_chests.open(player);
        }
    }
}
