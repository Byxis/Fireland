package fr.byxis.fireland.survival.equipment;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import java.time.Duration;
import java.util.Collection;
import java.util.function.Function;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEvent;

/**
 * Show their position to the player who uses a compass, and to their faction.
 */
public class CompassListener implements Listener
{
    private static final String ID = "compass";
    private static final int TICKS_PER_SECOND = 20;

    private final ItemCatalog m_items;
    private final int m_delayTicks;
    private final Function<Player, Collection<Player>> m_teammatesOf;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items       recognizes the compass
     * @param _delay       the time between two uses
     * @param _teammatesOf gives the connected members of the faction of a player, without this player
     * @param _messages    the texts
     */
    public CompassListener(ItemCatalog _items, Duration _delay, Function<Player, Collection<Player>> _teammatesOf,
                           Messages _messages)
    {
        this.m_items = _items;
        this.m_delayTicks = Math.toIntExact(_delay.toSeconds() * TICKS_PER_SECOND);
        this.m_teammatesOf = _teammatesOf;
        this.m_messages = _messages;
    }

    /**
     * Announce a position.
     *
     * @param _event the click
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onUse(PlayerInteractEvent _event)
    {
        ItemUse.of(_event, m_items, ID).filter(use -> !use.player().hasCooldown(use.item().getType())).ifPresent(use ->
        {
            Player player = use.player();
            player.setCooldown(use.item().getType(), m_delayTicks);
            Location place = player.getLocation();
            TagResolver position = TagResolver.resolver(Placeholder.unparsed("player", player.getName()),
                    number("x", place.getBlockX()), number("y", place.getBlockY()), number("z", place.getBlockZ()));
            m_messages.info(player, SurvivalMessage.COMPASS_OWN_POSITION, position);
            m_teammatesOf.apply(player).forEach(
                    teammate -> m_messages.info(teammate, SurvivalMessage.COMPASS_POSITION, position));
        });
    }
}
