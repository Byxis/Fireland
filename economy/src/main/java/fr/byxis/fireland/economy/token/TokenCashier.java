package fr.byxis.fireland.economy.token;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import org.bukkit.entity.Player;

/**
 * Sell something to a player for tokens: it takes the payment, tells the player, then delivers.
 * Call every method on the main thread.
 */
public class TokenCashier
{
    private final Tokens m_tokens;
    private final Messages m_messages;
    private final Set<UUID> m_waiting = new HashSet<>();

    /**
     * Create the cashier.
     *
     * @param _tokens   the tokens
     * @param _messages the texts
     */
    public TokenCashier(Tokens _tokens, Messages _messages)
    {
        this.m_tokens = _tokens;
        this.m_messages = _messages;
    }

    /**
     * Ask for a payment. While a player waits for the answer, their other purchases are ignored, so a double click pays
     * once. A payment that shares its invoice with others is not announced, because the player makes many of them.
     *
     * @param _player   the player
     * @param _purchase what the player buys
     * @param _deliver  delivers it, once it is paid. The player may have left in the meantime: what cannot be delivered
     *                  must be given back with {@link Tokens#refund(UUID, int, long)}
     */
    public void charge(Player _player, Purchase _purchase, Consumer<Invoice> _deliver)
    {
        charge(_player, _purchase, _deliver, () ->
        {
        });
    }

    /**
     * Ask for a payment like {@link #charge(Player, Purchase, Consumer)}, and know when nothing is bought, to release what
     * was set aside for it.
     *
     * @param _player    the player
     * @param _purchase  what the player buys
     * @param _deliver   delivers it, once it is paid
     * @param _onRefused runs if the payment is refused, or ignored because the player waits for another one
     */
    public void charge(Player _player, Purchase _purchase, Consumer<Invoice> _deliver, Runnable _onRefused)
    {
        if (!m_waiting.add(_player.getUniqueId()))
        {
            _onRefused.run();
        }
        else
        {
            m_tokens.pay(_player.getUniqueId(), _purchase, result ->
            {
                m_waiting.remove(_player.getUniqueId());
                finish(_player, _purchase, result, _deliver, _onRefused);
            });
        }
    }

    private void finish(Player _player, Purchase _purchase, PaymentResult _result, Consumer<Invoice> _deliver,
            Runnable _onRefused)
    {
        switch (_result)
        {
            case PaymentResult.Paid(Invoice invoice) ->
            {
                if (_purchase.operation() == null)
                {
                    m_messages.success(_player, EconomyMessage.TOKENS_PAID,
                            number("amount", _purchase.price()),
                            number("number", invoice.number()));
                }
                _deliver.accept(invoice);
            }
            case PaymentResult.Refused refused ->
            {
                m_messages.error(_player, refused == PaymentResult.Refused.NOT_ENOUGH
                        ? EconomyMessage.TOKENS_NOT_ENOUGH : EconomyMessage.UNAVAILABLE);
                _onRefused.run();
            }
        }
    }
}
