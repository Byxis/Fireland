package fr.byxis.fireland.hub.moderation;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import fr.byxis.fireland.hub.moderation.sheet.PlayerState;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * The line above the hotbar of a moderator in the mode. It reminds them of the mode, or describes the player they watch.
 */
public class WatchBar
{
    /** How often {@link #run} is called. The game erases the line after three seconds. */
    public static final long PERIOD_TICKS = 10;

    private final Watches m_watches;
    private final Function<Player, PlayerState> m_reader;
    private final Messages m_messages;

    /**
     * Create the line.
     *
     * @param _watches  who watches whom
     * @param _reader   reads the state of a player
     * @param _messages the texts
     */
    public WatchBar(Watches _watches, Function<Player, PlayerState> _reader, Messages _messages)
    {
        this.m_watches = _watches;
        this.m_reader = _reader;
        this.m_messages = _messages;
    }

    /**
     * Write the line again.
     *
     * @param _moderators the moderators in the mode
     */
    public void run(Collection<Player> _moderators)
    {
        _moderators.forEach(moderator -> moderator.sendActionBar(lineOf(moderator)));
    }

    private Component lineOf(Player _moderator)
    {
        return Optional.ofNullable(m_watches.targetOf(_moderator)).map(Bukkit::getPlayer)
                .map(target -> describe(_moderator, target))
                .orElseGet(() -> m_messages.text(_moderator, HubMessage.STAFF_BAR_MODE));
    }

    private Component describe(Player _moderator, Player _target)
    {
        PlayerState state = m_reader.apply(_target);
        PlayerState.Fight fight = state.fight();
        return m_messages.text(_moderator, HubMessage.STAFF_BAR_WATCHING,
                Placeholder.unparsed("player", _target.getName()),
                number("health", (long) Math.ceil(state.body().health())),
                Placeholder.component("item", itemOf(_moderator, _target)),
                Placeholder.component("combat", fight.isFighting()
                        ? m_messages.text(_moderator, HubMessage.STAFF_BAR_COMBAT, number("seconds", fight.secondsLeft()))
                        : Component.empty()));
    }

    private Component itemOf(Player _moderator, Player _target)
    {
        ItemStack item = _target.getInventory().getItemInMainHand();
        return item.isEmpty() ? m_messages.text(_moderator, HubMessage.STAFF_BAR_EMPTY_HAND) : item.effectiveName();
    }
}
