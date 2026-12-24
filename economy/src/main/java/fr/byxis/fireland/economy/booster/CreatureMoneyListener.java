package fr.byxis.fireland.economy.booster;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.Wallet;
import java.math.BigDecimal;
import java.util.random.RandomGenerator;
import org.bukkit.entity.Enemy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;

/**
 * Give a little money for one killed monster out of six, while a booster is active.
 */
public class CreatureMoneyListener implements Listener
{
    private static final int MONSTERS_PER_GIFT = 6;

    private final Boosters m_boosters;
    private final Wallet m_wallet;
    private final Messages m_messages;
    private final RandomGenerator m_random;

    /**
     * Create the listener.
     *
     * @param _boosters gives the active booster
     * @param _wallet   the pocket money
     * @param _messages the texts
     * @param _random   chooses the monsters and the amounts
     */
    public CreatureMoneyListener(Boosters _boosters, Wallet _wallet, Messages _messages, RandomGenerator _random)
    {
        this.m_boosters = _boosters;
        this.m_wallet = _wallet;
        this.m_messages = _messages;
        this.m_random = _random;
    }

    /**
     * Give the money to the player who killed a monster. A peaceful creature gives nothing, so a farm is not a source of money.
     *
     * @param _event the death
     */
    @EventHandler
    public void onDeath(EntityDeathEvent _event)
    {
        Player killer = _event.getEntity().getKiller();
        if (killer == null || !(_event.getEntity() instanceof Enemy))
        {
            return;
        }
        m_boosters.active().ifPresent(booster ->
        {
            if (m_random.nextInt(MONSTERS_PER_GIFT) == 0)
            {
                int amount = 1 + m_random.nextInt(booster.level().maximumCreatureMoney());
                m_wallet.give(killer, BigDecimal.valueOf(amount), Reason.BOOSTER);
                m_messages.info(killer, EconomyMessage.BOOSTER_CREATURE,
                        number("amount", amount));
            }
        });
    }
}
