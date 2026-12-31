package fr.byxis.fireland.common.weapon;

import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Repair the weapons of a player. WeaponMechanics only offers a command for it.
 */
public class WeaponRepair
{
    private final Plugin m_plugin;

    /**
     * Create the repair.
     *
     * @param _plugin the plugin whose server has WeaponMechanics
     */
    public WeaponRepair(Plugin _plugin)
    {
        this.m_plugin = _plugin;
    }

    /**
     * Repair every weapon of the inventory of a player.
     *
     * @param _player the player
     * @return whether the server has the command, the reason is logged if not
     */
    public boolean repairInventory(Player _player)
    {
        Server server = m_plugin.getServer();
        boolean isKnown = server.dispatchCommand(server.getConsoleSender(), "wm repair " + _player.getName() + " INVENTORY");
        if (!isKnown)
        {
            m_plugin.getLogger().severe("The weapons of " + _player.getName()
                    + " are not repaired: the command wm of WeaponMechanics is missing");
        }
        return isKnown;
    }
}
