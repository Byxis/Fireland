package fr.byxis.fireland.survival.vitals;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.survival.SurvivalMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.EquipmentSlot;

/**
 * Show the health of a player to the one who right clicks on them.
 */
public class HealthListener implements Listener
{
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _messages the texts
     */
    public HealthListener(Messages _messages)
    {
        this.m_messages = _messages;
    }

    /**
     * Show the health above the hotbar. A character that another plugin made is not connected, so it shows nothing.
     *
     * @param _event the click
     */
    @EventHandler
    public void onClick(PlayerInteractEntityEvent _event)
    {
        if (_event.getHand() == EquipmentSlot.HAND && _event.getRightClicked() instanceof Player target
                && target.isOnline())
        {
            Player reader = _event.getPlayer();
            reader.sendActionBar(m_messages.text(reader, SurvivalMessage.HEALTH,
                    Placeholder.unparsed("player", target.getName()),
                    number("health", Math.toIntExact(Math.round(target.getHealth())))));
        }
    }
}
