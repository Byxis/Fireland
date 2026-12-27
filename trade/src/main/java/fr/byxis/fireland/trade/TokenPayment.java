package fr.byxis.fireland.trade;

import org.bukkit.entity.Player;

/**
 * Charge tokens. The answer comes later, and only when the payment was accepted.
 */
@FunctionalInterface
public interface TokenPayment
{
    /**
     * Charge a player and deliver once the tokens are taken.
     *
     * @param _player  the player
     * @param _price   the number of tokens
     * @param _detail  what is bought, for the invoice
     * @param _deliver what to do once paid, on the main thread
     */
    void charge(Player _player, int _price, String _detail, Runnable _deliver);
}
