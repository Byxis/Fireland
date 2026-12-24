package fr.byxis.fireland.faction.bounty;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.core.session.PlayerDataSaveEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

/**
 * Links the bounties to the rest of the game: the deaths, the save, and the announcement of a payment.
 */
class BountyListener implements Listener
{
    private final Bounties m_bounties;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _bounties the bounties
     * @param _messages the texts
     */
    BountyListener(Bounties _bounties, Messages _messages)
    {
        this.m_bounties = _bounties;
        this.m_messages = _messages;
    }

    /**
     * Pay the player who caused a death, with a hit, a shot or an explosion.
     *
     * @param _event the death
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent _event)
    {
        Player target = _event.getEntity();
        Player killer = _event.getDamageSource().getCausingEntity() instanceof Player player ? player : target.getKiller();
        if (killer != null)
        {
            m_bounties.claim(killer, target);
        }
    }

    /**
     * Save every bounty at the same moment as the pockets.
     *
     * @param _event the save of the players
     */
    @EventHandler
    public void onSave(PlayerDataSaveEvent _event)
    {
        m_bounties.save();
    }

    /**
     * Tell the server who received a bounty.
     *
     * @param _event the payment
     */
    @EventHandler
    public void onPaid(BountyPaidEvent _event)
    {
        TagResolver values = TagResolver.resolver(number("money", _event.getAmount()),
                Placeholder.unparsed("killer", _event.getKiller().getName()),
                Placeholder.unparsed("target", _event.getTarget().getName()));
        for (Player player : Bukkit.getOnlinePlayers())
        {
            if (player.equals(_event.getKiller()))
            {
                m_messages.success(player, BountyMessage.PAID_KILLER, values);
            }
            else if (player.equals(_event.getTarget()))
            {
                m_messages.error(player, BountyMessage.PAID_TARGET, values);
            }
            else
            {
                m_messages.info(player, BountyMessage.PAID_EVERYONE, values);
            }
        }
    }
}
