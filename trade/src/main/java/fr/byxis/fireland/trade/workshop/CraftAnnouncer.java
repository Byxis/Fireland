package fr.byxis.fireland.trade.workshop;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.trade.TradeMessage;
import java.time.Instant;
import java.time.InstantSource;
import java.util.Collection;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

/**
 * Tell the connected players when an item of their workshop is finished. The items that finished while a player was away
 * are not announced here, because the summary of the connection counts them.
 */
public class CraftAnnouncer
{
    private static final String SOUND = "minecraft:entity.experience_orb.pickup";

    private final Workshop m_workshop;
    private final WorkshopMenu m_menu;
    private final Messages m_messages;
    private final InstantSource m_clock;
    private Instant m_checkedAt;

    /**
     * Create the announcer. The items that are already ready are not announced.
     *
     * @param _workshop the workshop
     * @param _menu     gives the names of the items
     * @param _messages the texts
     * @param _clock    the current time
     */
    public CraftAnnouncer(Workshop _workshop, WorkshopMenu _menu, Messages _messages, InstantSource _clock)
    {
        this.m_workshop = _workshop;
        this.m_menu = _menu;
        this.m_messages = _messages;
        this.m_clock = _clock;
        this.m_checkedAt = _clock.instant();
    }

    /**
     * Announce the items that finished since the last call.
     *
     * @param _players the connected players
     */
    public void run(Collection<? extends Player> _players)
    {
        Instant now = m_clock.instant();
        _players.forEach(player -> announce(player, now));
        m_checkedAt = now;
    }

    private void announce(Player _player, Instant _now)
    {
        for (Craft craft : m_workshop.benchOf(_player).crafts())
        {
            if (craft.isReady(_now) && !craft.isReady(m_checkedAt))
            {
                m_messages.success(_player, TradeMessage.CRAFT_FINISHED,
                        Placeholder.component("item", m_menu.nameOf(craft.recipe())));
                _player.playSound(_player.getLocation(), SOUND, SoundCategory.AMBIENT, 1, 1);
            }
        }
    }
}
