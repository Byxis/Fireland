package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bukkit.entity.Player;

/**
 * Pocket money for the tests, without Vault. This class contains no test.
 */
public class MemoryWallet implements Wallet
{
    private final Map<UUID, BigDecimal> m_balances = new HashMap<>();
    private final List<String> m_changes = new ArrayList<>();
    private boolean m_isBroken;

    @Override
    public BigDecimal balance(Player _player)
    {
        return m_balances.getOrDefault(_player.getUniqueId(), BigDecimal.ZERO);
    }

    @Override
    public boolean pay(Player _player, BigDecimal _amount, Reason _reason)
    {
        return balance(_player).compareTo(_amount) >= 0 && change(_player, _amount.negate(), _reason);
    }

    @Override
    public boolean give(Player _player, BigDecimal _amount, Reason _reason)
    {
        return change(_player, _amount, _reason);
    }

    /**
     * Set the balance of a player, without recording a change.
     *
     * @param _player the player
     * @param _amount the new balance, such as {@code 12.50}
     */
    public void set(Player _player, String _amount)
    {
        m_balances.put(_player.getUniqueId(), new BigDecimal(_amount));
    }

    /**
     * Refuse every change from now on, as the economy plugin could do.
     */
    public void breakDown()
    {
        m_isBroken = true;
    }

    /**
     * Get what happened.
     *
     * @return each change, written {@code -10 DEATH}
     */
    public List<String> changes()
    {
        return List.copyOf(m_changes);
    }

    private boolean change(Player _player, BigDecimal _amount, Reason _reason)
    {
        if (m_isBroken)
        {
            return false;
        }
        if (_amount.signum() != 0)
        {
            m_balances.merge(_player.getUniqueId(), _amount, BigDecimal::add);
            m_changes.add(_amount.toPlainString() + " " + _reason);
        }
        return true;
    }
}
