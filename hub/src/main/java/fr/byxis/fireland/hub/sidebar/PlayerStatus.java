package fr.byxis.fireland.hub.sidebar;

import java.util.Optional;
import org.bukkit.entity.Player;

/**
 * What the sidebar shows but no module owns yet. The plugin answers from its old code, until each part has its module.
 */
public interface PlayerStatus
{
    /**
     * Get the infection of a player.
     *
     * @param _player the player
     * @return the name of the infection, or nothing if they are healthy
     */
    Optional<String> infectionOf(Player _player);

    /**
     * Get the stealth of a player.
     *
     * @param _player the player
     * @return how well they are hidden
     */
    SidebarContent.Stealth stealthOf(Player _player);

    /**
     * Tell if someone put a bounty on a player.
     *
     * @param _player the player
     * @return true if they have a bounty
     */
    boolean isWanted(Player _player);
}
