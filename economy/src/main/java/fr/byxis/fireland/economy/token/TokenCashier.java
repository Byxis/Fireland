package fr.byxis.fireland.economy.token;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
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
        if (m_waiting.add(_player.getUniqueId()))
        {
            m_tokens.pay(_player.getUniqueId(), _purchase, result ->
            {
                m_waiting.remove(_player.getUniqueId());
                finish(_player, _purchase, result, _deliver);
            });
        }
    }

    private void finish(Player _player, Purchase _purchase, PaymentResult _result, Consumer<Invoice> _deliver)
    {
        switch (_result)
        {
            case PaymentResult.Paid(Invoice invoice) ->
            {
                if (_purchase.operation() == null)
                {
                    m_messages.success(_player, EconomyMessage.TOKENS_PAID,
                            Placeholder.unparsed("amount", String.valueOf(_purchase.price())),
                            Placeholder.unparsed("number", String.valueOf(invoice.number())));
                }
                _deliver.accept(invoice);
            }
            case PaymentResult.Refused.NOT_ENOUGH -> m_messages.error(_player, EconomyMessage.TOKENS_NOT_ENOUGH);
            default -> m_messages.error(_player, EconomyMessage.UNAVAILABLE);
        }
    }
}
