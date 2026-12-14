package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.entity.Player;

/**
 * The pocket money kept by the economy plugin of the server. This is the only class that knows Vault.
 */
public class VaultWallet implements Wallet
{
    private final Economy m_economy;
    private final EventPublisher m_events;
    private final Logger m_logger;

    /**
     * Create the wallet.
     *
     * @param _economy the economy found by Vault
     * @param _events  announces the changes
     * @param _logger  where the failures are written
     */
    public VaultWallet(Economy _economy, EventPublisher _events, Logger _logger)
    {
        this.m_economy = _economy;
        this.m_events = _events;
        this.m_logger = _logger;
    }

    @Override
    public BigDecimal balance(Player _player)
    {
        return BigDecimal.valueOf(m_economy.getBalance(_player));
    }

    @Override
    public boolean pay(Player _player, BigDecimal _amount, Reason _reason)
    {
        if (isZero(_amount))
        {
            return true;
        }
        double amount = _amount.doubleValue();
        return m_economy.has(_player, amount)
                && finish(m_economy.withdrawPlayer(_player, amount), _player, _amount.negate(), _reason);
    }

    @Override
    public boolean give(Player _player, BigDecimal _amount, Reason _reason)
    {
        return isZero(_amount)
                || finish(m_economy.depositPlayer(_player, _amount.doubleValue()), _player, _amount, _reason);
    }

    private static boolean isZero(BigDecimal _amount)
    {
        if (_amount.signum() < 0)
        {
            throw new IllegalArgumentException("The amount cannot be negative: " + _amount);
        }
        return _amount.signum() == 0;
    }

    private boolean finish(EconomyResponse _response, Player _player, BigDecimal _amount, Reason _reason)
    {
        if (!_response.transactionSuccess())
        {
            m_logger.log(Level.SEVERE, "{0} $ for {1} ({2}) was refused: {3}",
                    new Object[] {_amount, _player.getName(), _reason, _response.errorMessage});
            return false;
        }
        m_events.publish(new MoneyChangedEvent(_player, _amount, _reason));
        return true;
    }
}
