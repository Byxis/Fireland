package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;

/**
 * Gives the pocket money to the other plugins, through Vault. They look for an economy while they start, so it is announced
 * before the money is loaded. Until then every payment is refused. This is the only class that knows Vault.
 */
public class VaultEconomy implements Economy
{
    private static final String CURRENCY = "$";
    private static final EconomyResponse NO_BANK = new EconomyResponse(0, 0,
            EconomyResponse.ResponseType.NOT_IMPLEMENTED, "The banks belong to the menus of Fireland");

    private volatile PlayerDirectory m_players;
    private volatile Purses m_purses;

    /**
     * Accept the payments from now on.
     *
     * @param _purses  the loaded balances
     * @param _players finds a player from a name
     */
    public void open(Purses _purses, PlayerDirectory _players)
    {
        this.m_players = _players;
        this.m_purses = _purses;
    }

    @Override
    public boolean isEnabled()
    {
        return m_purses != null;
    }

    @Override
    public String getName()
    {
        return "Fireland";
    }

    @Override
    public boolean hasBankSupport()
    {
        return false;
    }

    @Override
    public int fractionalDigits()
    {
        return 2;
    }

    @Override
    public String format(double _amount)
    {
        return Purses.round(BigDecimal.valueOf(_amount)).toPlainString() + CURRENCY;
    }

    @Override
    public String currencyNamePlural()
    {
        return CURRENCY;
    }

    @Override
    public String currencyNameSingular()
    {
        return CURRENCY;
    }

    @Override
    public boolean hasAccount(OfflinePlayer _player)
    {
        return true;
    }

    @Override
    public boolean hasAccount(OfflinePlayer _player, String _world)
    {
        return true;
    }

    @Override
    @Deprecated
    public boolean hasAccount(String _player)
    {
        return find(_player).isPresent();
    }

    @Override
    @Deprecated
    public boolean hasAccount(String _player, String _world)
    {
        return find(_player).isPresent();
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer _player)
    {
        return true;
    }

    @Override
    public boolean createPlayerAccount(OfflinePlayer _player, String _world)
    {
        return true;
    }

    @Override
    @Deprecated
    public boolean createPlayerAccount(String _player)
    {
        return find(_player).isPresent();
    }

    @Override
    @Deprecated
    public boolean createPlayerAccount(String _player, String _world)
    {
        return find(_player).isPresent();
    }

    @Override
    public double getBalance(OfflinePlayer _player)
    {
        return balance(_player.getUniqueId());
    }

    @Override
    public double getBalance(OfflinePlayer _player, String _world)
    {
        return getBalance(_player);
    }

    @Override
    @Deprecated
    public double getBalance(String _player)
    {
        return find(_player).map(this::balance).orElse(0.0);
    }

    @Override
    @Deprecated
    public double getBalance(String _player, String _world)
    {
        return getBalance(_player);
    }

    @Override
    public boolean has(OfflinePlayer _player, double _amount)
    {
        return getBalance(_player) >= _amount;
    }

    @Override
    public boolean has(OfflinePlayer _player, String _world, double _amount)
    {
        return has(_player, _amount);
    }

    @Override
    @Deprecated
    public boolean has(String _player, double _amount)
    {
        return getBalance(_player) >= _amount;
    }

    @Override
    @Deprecated
    public boolean has(String _player, String _world, double _amount)
    {
        return has(_player, _amount);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer _player, double _amount)
    {
        return change(_player.getUniqueId(), _amount, -1);
    }

    @Override
    public EconomyResponse withdrawPlayer(OfflinePlayer _player, String _world, double _amount)
    {
        return withdrawPlayer(_player, _amount);
    }

    @Override
    @Deprecated
    public EconomyResponse withdrawPlayer(String _player, double _amount)
    {
        return find(_player).map(uuid -> change(uuid, _amount, -1))
                .orElseGet(() -> refuse("Unknown player"));
    }

    @Override
    @Deprecated
    public EconomyResponse withdrawPlayer(String _player, String _world, double _amount)
    {
        return withdrawPlayer(_player, _amount);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer _player, double _amount)
    {
        return change(_player.getUniqueId(), _amount, 1);
    }

    @Override
    public EconomyResponse depositPlayer(OfflinePlayer _player, String _world, double _amount)
    {
        return depositPlayer(_player, _amount);
    }

    @Override
    @Deprecated
    public EconomyResponse depositPlayer(String _player, double _amount)
    {
        return find(_player).map(uuid -> change(uuid, _amount, 1))
                .orElseGet(() -> refuse("Unknown player"));
    }

    @Override
    @Deprecated
    public EconomyResponse depositPlayer(String _player, String _world, double _amount)
    {
        return depositPlayer(_player, _amount);
    }

    @Override
    public EconomyResponse createBank(String _name, OfflinePlayer _player)
    {
        return NO_BANK;
    }

    @Override
    @Deprecated
    public EconomyResponse createBank(String _name, String _player)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse deleteBank(String _name)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse bankBalance(String _name)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse bankHas(String _name, double _amount)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse bankWithdraw(String _name, double _amount)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse bankDeposit(String _name, double _amount)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse isBankOwner(String _name, OfflinePlayer _player)
    {
        return NO_BANK;
    }

    @Override
    @Deprecated
    public EconomyResponse isBankOwner(String _name, String _player)
    {
        return NO_BANK;
    }

    @Override
    public EconomyResponse isBankMember(String _name, OfflinePlayer _player)
    {
        return NO_BANK;
    }

    @Override
    @Deprecated
    public EconomyResponse isBankMember(String _name, String _player)
    {
        return NO_BANK;
    }

    @Override
    public List<String> getBanks()
    {
        return List.of();
    }

    private Optional<UUID> find(String _name)
    {
        return isEnabled() ? m_players.findByName(_name).map(KnownPlayer::uuid) : Optional.empty();
    }

    private double balance(UUID _player)
    {
        return isEnabled() ? m_purses.balance(_player).doubleValue() : 0;
    }

    private EconomyResponse change(UUID _player, double _amount, int _sign)
    {
        if (!isEnabled())
        {
            return refuse("The money is not loaded yet");
        }
        if (!Double.isFinite(_amount) || _amount < 0)
        {
            return refuse("The amount is not valid");
        }
        if (!m_purses.add(_player, BigDecimal.valueOf(_amount * _sign)))
        {
            return refuse("The balance would be negative or too high");
        }
        return new EconomyResponse(_amount, balance(_player), EconomyResponse.ResponseType.SUCCESS, null);
    }

    private static EconomyResponse refuse(String _reason)
    {
        return new EconomyResponse(0, 0, EconomyResponse.ResponseType.FAILURE, _reason);
    }
}
