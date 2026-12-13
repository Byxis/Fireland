package fr.byxis.fireland.economy.bank;

import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.stream.Stream;
import org.bukkit.entity.Player;

/**
 * The money and the levels of the banks of the connected players. The bank only holds whole dollars: the cents stay in
 * the pocket.
 */
public class Bank
{
    /** The level that opens the chests offered by a rank. */
    public static final int BONUS_LEVEL = 5;

    private final SessionStore<BankAccount> m_accounts;
    private final Wallet m_wallet;

    /**
     * Create the bank.
     *
     * @param _accounts the accounts of the connected players
     * @param _wallet   the pocket money
     */
    public Bank(SessionStore<BankAccount> _accounts, Wallet _wallet)
    {
        this.m_accounts = _accounts;
        this.m_wallet = _wallet;
    }

    /**
     * Get the account of a player.
     *
     * @param _player the player, who must be connected
     * @return the money and the level
     */
    public BankAccount account(Player _player)
    {
        return m_accounts.find(_player.getUniqueId()).orElseThrow();
    }

    /**
     * Count the items that the bank of a player can hold, with the bonus of their rank.
     *
     * @param _player the player
     * @return the number of slots
     */
    public int slots(Player _player)
    {
        BankLevel level = BankLevel.of(account(_player).level());
        if (level.number() < BONUS_LEVEL)
        {
            return level.slots();
        }
        long bonuses = Stream.of(EconomyPermission.BANK_BONUS_1, EconomyPermission.BANK_BONUS_2,
                EconomyPermission.BANK_BONUS_3).filter(bonus -> bonus.isGivenTo(_player)).count();
        return level.slots() + (int) bonuses * BankChest.SIZE;
    }

    /**
     * Move money from the pocket to the bank, as much as possible.
     *
     * @param _player the player
     * @param _wanted the money to move at most
     * @return the money that moved
     */
    public int deposit(Player _player, int _wanted)
    {
        BankAccount account = account(_player);
        int room = BankLevel.of(account.level()).maximumMoney() - account.money();
        BigDecimal pocket = m_wallet.balance(_player).setScale(0, RoundingMode.DOWN);
        int amount = pocket.min(BigDecimal.valueOf(Math.min(room, _wanted))).intValue();
        if (amount <= 0 || !m_wallet.pay(_player, BigDecimal.valueOf(amount), Reason.BANK_TRANSFER))
        {
            return 0;
        }
        addMoney(_player, amount);
        return amount;
    }

    /**
     * Move money from the bank to the pocket, as much as possible.
     *
     * @param _player the player
     * @param _wanted the money to move at most
     * @return the money that moved
     */
    public int withdraw(Player _player, int _wanted)
    {
        int amount = Math.min(_wanted, account(_player).money());
        if (amount <= 0 || !m_wallet.give(_player, BigDecimal.valueOf(amount), Reason.BANK_TRANSFER))
        {
            return 0;
        }
        addMoney(_player, -amount);
        return amount;
    }

    /**
     * Buy the next level with pocket money.
     *
     * @param _player the player
     * @return what happened
     */
    public UpgradeResult upgrade(Player _player)
    {
        BankLevel level = BankLevel.of(account(_player).level());
        if (level.next().isEmpty())
        {
            return UpgradeResult.MAXIMUM;
        }
        if (!m_wallet.pay(_player, BigDecimal.valueOf(level.upgradePrice()), Reason.BANK_UPGRADE))
        {
            return UpgradeResult.TOO_EXPENSIVE;
        }
        replaceLevel(_player, level.number() + 1);
        return UpgradeResult.UPGRADED;
    }

    /**
     * Give a new value to the money, for the staff.
     *
     * @param _player the player
     * @param _money  the money, zero or more
     */
    public void replaceMoney(Player _player, int _money)
    {
        m_accounts.update(_player.getUniqueId(), account -> account.withMoney(_money));
    }

    /**
     * Give a new level to the bank.
     *
     * @param _player the player
     * @param _level  the number of the level
     */
    public void replaceLevel(Player _player, int _level)
    {
        m_accounts.update(_player.getUniqueId(), account -> account.withLevel(BankLevel.of(_level).number()));
    }

    private void addMoney(Player _player, int _amount)
    {
        m_accounts.update(_player.getUniqueId(), account -> account.withMoney(account.money() + _amount));
    }

    /**
     * The answer to a player who wants the next level.
     */
    public enum UpgradeResult
    {
        /** The bank has a new level. */
        UPGRADED,
        /** The player does not have enough pocket money. */
        TOO_EXPENSIVE,
        /** There is no better level. */
        MAXIMUM
    }
}
