package fr.byxis.fireland.utilities;

import fr.byxis.fireland.Fireland;
import java.util.HashMap;
import java.util.UUID;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.plugin.java.JavaPlugin;

public class PermissionUtilities
{

    private static final LuckPerms API = LuckPermsProvider.get();

    /**
     * Checks if a player has a specific permission.
     *
     * @param _player
     *            The player to check
     * @param _permission
     *            The permission to check for
     *
     * @return true if the player has the permission, false otherwise
     */
    public static boolean hasPermission(Player _player, String _permission)
    {
        if (_player == null || _permission == null || _permission.isEmpty())
        {
            return false;
        }
        return hasPermission(_player.getUniqueId(), _permission);
    }

    /**
     * Checks if a player has a specific permission.
     *
     * @param _playerUUID
     *            The uuid of the player to check
     * @param _permission
     *            The permission to check for
     *
     * @return true if the player has the permission, false otherwise
     */
    public static boolean hasPermission(UUID _playerUUID, String _permission)
    {
        if (_playerUUID == null || _permission == null || _permission.isEmpty())
        {
            return false;
        }

        User user = API.getUserManager().getUser(_playerUUID);
        if (user == null)
        {
            return false;
        }

        return user.getCachedData().getPermissionData().checkPermission(_permission).asBoolean();
    }

    public static void commandExecutor(Player p, String cmd, String perm)
    {
        HashMap<UUID, PermissionAttachment> perms = new HashMap<UUID, PermissionAttachment>();

        PermissionAttachment attachment = p.addAttachment(JavaPlugin.getPlugin(Fireland.class));
        perms.put(p.getUniqueId(), attachment);

        PermissionAttachment permissions = perms.get(p.getUniqueId());

        try
        {
            permissions.setPermission(perm, true);
            Bukkit.dispatchCommand(p, cmd);
        }
        catch (Exception e1)
        {
            e1.printStackTrace();
        }
        finally
        {
            perms.get(p.getUniqueId()).unsetPermission(perm);
        }
    }
}
