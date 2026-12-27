package fr.byxis.fireland.trade.shop;

import org.bukkit.entity.Player;

/**
 * The permissions that a player keeps for good, such as the skins and the familiars.
 */
public interface Grants
{
    /**
     * Tell if a player already has a permission.
     *
     * @param _player     the player
     * @param _permission the permission
     * @return whether it is owned
     */
    boolean owns(Player _player, String _permission);

    /**
     * Give a permission for good.
     *
     * @param _player     the player
     * @param _permission the permission
     */
    void grant(Player _player, String _permission);
}
