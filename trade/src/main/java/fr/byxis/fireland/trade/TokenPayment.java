package fr.byxis.fireland.trade;

import fr.byxis.fireland.economy.token.Purchase;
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
     * @param _player   the player
     * @param _purchase the price, the reason and what is bought, for the invoice
     * @param _deliver  what to do once paid, on the main thread
     */
    void charge(Player _player, Purchase _purchase, Runnable _deliver);
}
