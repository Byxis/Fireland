package fr.byxis.fireland.progression.nation;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.token.Invoice;
import fr.byxis.fireland.economy.token.Purchase;
import fr.byxis.fireland.economy.token.TokenCashier;
import fr.byxis.fireland.economy.token.Tokens;
import fr.byxis.fireland.economy.wallet.Wallet;
import fr.byxis.fireland.progression.ProgressionMessage;
import java.math.BigDecimal;
import org.bukkit.entity.Player;

/**
 * Sell the right to choose another nation, for tokens and money at the same time. All three are saved together with the
 * world, so a crash undoes the whole sale or nothing.
 */
public class NationShop
{
    private final Nations m_nations;
    private final Wallet m_wallet;
    private final Tokens m_tokens;
    private final TokenCashier m_cashier;
    private final Messages m_messages;

    /**
     * Create the shop.
     *
     * @param _nations  the nations
     * @param _wallet   the pocket money
     * @param _tokens   gives back the tokens if the sale fails
     * @param _cashier  takes the tokens
     * @param _messages the texts
     */
    public NationShop(Nations _nations, Wallet _wallet, Tokens _tokens, TokenCashier _cashier, Messages _messages)
    {
        this.m_nations = _nations;
        this.m_wallet = _wallet;
        this.m_tokens = _tokens;
        this.m_cashier = _cashier;
        this.m_messages = _messages;
    }

    /**
     * Sell the right. A player who leaves during the payment receives the tokens back.
     *
     * @param _player   the player
     * @param _onBought runs once the player has the right
     */
    public void buyChoice(Player _player, Runnable _onBought)
    {
        ChangePrice price = m_nations.changePrice(_player);
        BigDecimal money = BigDecimal.valueOf(price.money());
        if (m_wallet.balance(_player).compareTo(money) < 0)
        {
            m_messages.error(_player, ProgressionMessage.NATION_NOT_ENOUGH_MONEY);
            return;
        }
        m_cashier.charge(_player, Purchase.of(price.tokens(), Reason.NATION, "").savedWithWorld(),
                invoice -> deliver(_player, money, invoice, _onBought));
    }

    private void deliver(Player _player, BigDecimal _money, Invoice _invoice, Runnable _onBought)
    {
        if (!m_wallet.pay(_player, _money, Reason.NATION))
        {
            refund(_player, _invoice);
            m_messages.error(_player, ProgressionMessage.NATION_NOT_ENOUGH_MONEY);
        }
        else if (m_nations.allowChoice(_player))
        {
            _onBought.run();
        }
        else
        {
            refund(_player, _invoice);
            m_wallet.give(_player, _money, Reason.NATION);
        }
    }

    private void refund(Player _player, Invoice _invoice)
    {
        m_tokens.refund(_player.getUniqueId(), -_invoice.amount(), _invoice.number());
    }
}
