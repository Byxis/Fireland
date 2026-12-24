package fr.byxis.fireland.hub.menu;

import org.bukkit.entity.Player;

/**
 * The menus that no module owns yet. The plugin opens the old ones, until each has its module.
 */
public interface LegacyMenus
{
    /**
     * Open the calendar of the nests.
     *
     * @param _player who reads it
     */
    void openNests(Player _player);

    /**
     * Open the bounties.
     *
     * @param _player who reads it
     */
    void openBounties(Player _player);
}
