package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.core.event.EventPublisher;
import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * The pocket money as the plugin uses it: each change of a connected player is announced. Call it on the main thread.
 */
public class PocketMoney implements Wallet
{
    private final Purses m_purses;
    private final EventPublisher m_events;

    /**
     * Create the pocket money.
     *
     * @param _purses the balances
     * @param _events announces the changes
     */
    public PocketMoney(Purses _purses, EventPublisher _events)
    {
        this.m_purses = _purses;
        this.m_events = _events;
    }

    @Override
    public BigDecimal balance(Player _player)
    {
        return balance(_player.getUniqueId());
    }

    /**
     * Get the money of a player, connected or not.
     *
     * @param _player the player
     * @return the balance
     */
    public BigDecimal balance(UUID _player)
    {
        return m_purses.balance(_player);
    }

    @Override
    public boolean pay(Player _player, BigDecimal _amount, Reason _reason)
    {
        return change(_player.getUniqueId(), requirePositive(_amount).negate(), _reason);
    }

    @Override
    public boolean give(Player _player, BigDecimal _amount, Reason _reason)
    {
        return change(_player.getUniqueId(), requirePositive(_amount), _reason);
    }

    /**
     * Add or remove the money of a player, connected or not.
     *
     * @param _player the player
     * @param _amount what to add, negative to remove it
     * @param _reason why
     * @return false if the balance would be negative or too high, then nothing changes
     */
    public boolean change(UUID _player, BigDecimal _amount, Reason _reason)
    {
        BigDecimal amount = Purses.round(_amount);
        if (amount.signum() == 0)
        {
            return true;
        }
        if (!m_purses.add(_player, amount))
        {
            return false;
        }
        Optional.ofNullable(Bukkit.getPlayer(_player))
                .ifPresent(player -> m_events.publish(new MoneyChangedEvent(player, amount, _reason)));
        return true;
    }

    private static BigDecimal requirePositive(BigDecimal _amount)
    {
        if (_amount.signum() < 0)
        {
            throw new IllegalArgumentException("The amount is negative: " + _amount);
        }
        return _amount;
    }
}
