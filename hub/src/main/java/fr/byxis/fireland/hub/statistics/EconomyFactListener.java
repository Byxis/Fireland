package fr.byxis.fireland.hub.statistics;

import fr.byxis.fireland.analytics.fact.PlayerFacts;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.TokensChangedEvent;
import fr.byxis.fireland.economy.wallet.MoneyChangedEvent;
import java.math.BigDecimal;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

/**
 * Keep where the money and the tokens come from and where they go, to balance the game. The economy does not know the
 * statistics, and the statistics do not know the economy.
 */
public class EconomyFactListener implements Listener
{
    private final PlayerFacts m_facts;

    /**
     * Create the listener.
     *
     * @param _facts where the facts are recorded
     */
    public EconomyFactListener(PlayerFacts _facts)
    {
        this.m_facts = _facts;
    }

    /**
     * Record a change of the pocket money. A transfer with the bank is neither a gain nor an expense.
     *
     * @param _event the change
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onMoneyChanged(MoneyChangedEvent _event)
    {
        if (_event.getReason() != Reason.BANK_TRANSFER)
        {
            record(EconomyFactType.MONEY_EARNED, EconomyFactType.MONEY_SPENT, _event.getPlayer(), _event.getAmount(),
                    _event.getReason());
        }
    }

    /**
     * Record a change of the tokens. A fact needs a place, so a player who is not connected is ignored: the invoice
     * keeps the change anyway.
     *
     * @param _event the change
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onTokensChanged(TokensChangedEvent _event)
    {
        Player player = Bukkit.getPlayer(_event.getPlayerId());
        if (player != null)
        {
            record(EconomyFactType.TOKENS_EARNED, EconomyFactType.TOKENS_SPENT, player,
                    BigDecimal.valueOf(_event.getAmount()), _event.getReason());
        }
    }

    private void record(EconomyFactType _gain, EconomyFactType _expense, Player _player, BigDecimal _amount,
            Reason _reason)
    {
        m_facts.record(_amount.signum() > 0 ? _gain : _expense, _player, _reason.name(), _amount.abs());
    }
}
