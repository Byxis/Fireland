package fr.byxis.fireland.trade.shop;

import fr.byxis.fireland.economy.token.Purchase;
import org.bukkit.entity.Player;

/**
 * The permissions that a player keeps for good, such as the skins and the familiars.
 */
public interface Grants
{
    /**
     * Tell if a player was given a permission. A permission that an operator has only by default does not count.
     *
     * @param _player     the player
     * @param _permission the permission
     * @return whether it is owned
     */
    boolean owns(Player _player, String _permission);

    /**
     * Give a permission for good, once it is paid with money.
     *
     * @param _player     the player
     * @param _permission the permission
     */
    void grant(Player _player, String _permission);

    /**
     * Sell a permission for tokens. It is given only once the tokens are taken, and given later if the server stops between
     * the two.
     *
     * @param _player     the player
     * @param _purchase   what the player pays
     * @param _permission what the player receives
     * @param _onGiven    runs once the player has it
     */
    void sell(Player _player, Purchase _purchase, String _permission, Runnable _onGiven);
}
