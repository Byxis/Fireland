package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import org.bukkit.entity.Player;

/**
 * The pocket money of the connected players. Call every method on the main thread.
 */
public interface Wallet
{
    /**
     * Get the pocket money of a player.
     *
     * @param _player the player
     * @return the balance
     */
    BigDecimal balance(Player _player);

    /**
     * Take money, only if the player has enough of it.
     *
     * @param _player the player
     * @param _amount the money, zero or more. Zero is always accepted and does nothing
     * @param _reason why the player pays
     * @return whether the player paid
     */
    boolean pay(Player _player, BigDecimal _amount, Reason _reason);

    /**
     * Give money.
     *
     * @param _player the player
     * @param _amount the money, zero or more. Zero is always accepted and does nothing
     * @param _reason why the player receives it
     * @return whether the player received it
     */
    boolean give(Player _player, BigDecimal _amount, Reason _reason);
}
