package fr.byxis.fireland.link;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.Node;
import org.bukkit.entity.Player;

/**
 * Give permissions for ever, with LuckPerms.
 */
public final class StoredPermissions
{
    private final Logger m_logger;

    /**
     * Create the access.
     *
     * @param _logger where the failures are written
     */
    public StoredPermissions(Logger _logger)
    {
        this.m_logger = _logger;
    }

    /**
     * Give a permission to a player, connected or not. Giving it twice changes nothing.
     *
     * @param _player     the player
     * @param _permission the permission
     * @return what completes once LuckPerms stored it
     */
    public CompletableFuture<Void> store(UUID _player, String _permission)
    {
        return LuckPermsProvider.get().getUserManager()
                .modifyUser(_player, user -> user.data().add(Node.builder(_permission).build()));
    }

    /**
     * Give a permission to a connected player. A failure is written in the log, with what is missing.
     *
     * @param _player     the player
     * @param _permission the permission
     */
    public void give(Player _player, String _permission)
    {
        store(_player.getUniqueId(), _permission).exceptionally(failure ->
        {
            m_logger.log(Level.SEVERE, failure,
                    () -> "The permission " + _permission + " was not given to " + _player.getName());
            return null;
        });
    }
}
