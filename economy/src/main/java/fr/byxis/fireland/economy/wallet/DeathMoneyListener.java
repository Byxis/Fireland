package fr.byxis.fireland.economy.wallet;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.Reason;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.IntSupplier;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Take half of the pocket money of a player who dies. The player who killed them receives it, with a bonus paid by the
 * server while a booster is active.
 */
public class DeathMoneyListener implements Listener
{
    private static final BigDecimal HALF = new BigDecimal("0.5");
    private static final int CENTS = 2;

    private final Wallet m_wallet;
    private final IntSupplier m_bonusPercent;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _wallet       the pocket money
     * @param _bonusPercent gives the bonus of the killer, in percent
     * @param _messages     the texts
     */
    public DeathMoneyListener(Wallet _wallet, IntSupplier _bonusPercent, Messages _messages)
    {
        this.m_wallet = _wallet;
        this.m_bonusPercent = _bonusPercent;
        this.m_messages = _messages;
    }

    /**
     * Move the money.
     *
     * @param _event the death
     */
    @EventHandler(ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player killed = _event.getEntity();
        BigDecimal loss = m_wallet.balance(killed).multiply(HALF).setScale(CENTS, RoundingMode.DOWN);
        if (loss.signum() <= 0 || !m_wallet.pay(killed, loss, Reason.DEATH))
        {
            return;
        }
        tell(killed, EconomyMessage.DEATH_LOSS, loss, killed);
        Player killer = killed.getKiller();
        if (killer == null || killer.equals(killed))
        {
            return;
        }
        BigDecimal bonus = loss.multiply(BigDecimal.valueOf(m_bonusPercent.getAsInt()))
                .movePointLeft(2).setScale(CENTS, RoundingMode.DOWN);
        m_wallet.give(killer, loss, Reason.KILL);
        m_wallet.give(killer, bonus, Reason.BOOSTER);
        tell(killer, EconomyMessage.DEATH_GAIN, loss.add(bonus), killed);
    }

    private void tell(Player _reader, MessageKey _key, BigDecimal _amount, Player _killed)
    {
        m_messages.info(_reader, _key, Placeholder.unparsed("amount", _amount.toPlainString()),
                Placeholder.unparsed("player", _killed.getName()));
    }
}
