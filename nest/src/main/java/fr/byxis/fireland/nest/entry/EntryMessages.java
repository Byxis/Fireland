package fr.byxis.fireland.nest.entry;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.definition.EntryCondition;
import fr.byxis.fireland.nest.definition.Nest;
import java.time.Duration;
import java.util.Optional;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/**
 * Tells the players about the invitations and the refusals.
 */
public class EntryMessages
{
    /** Longer than an invitation, so a late click receives an answer. */
    private static final Duration CLICK_LIFE = Duration.ofMinutes(10);
    private static final String PLAYER = "player";

    private final Messages m_messages;
    private final NestTexts m_texts;
    private final ItemCatalog m_items;

    /**
     * Create the service.
     *
     * @param _messages the texts
     * @param _items    gives the name of the items
     */
    public EntryMessages(Messages _messages, ItemCatalog _items)
    {
        this.m_messages = _messages;
        this.m_texts = new NestTexts(_messages);
        this.m_items = _items;
    }

    /**
     * Tell someone why they cannot do something.
     *
     * @param _player  the player, or the console
     * @param _refusal the reason
     */
    public void refuse(Audience _player, Refusal _refusal)
    {
        m_messages.error(_player, NestMessage.REFUSED, Placeholder.component("reason", reason(_player, _refusal)));
    }

    void explain(Player _leader, Player _guest, Refusal _refusal)
    {
        m_messages.error(_leader, NestMessage.INVITATION_REFUSED, Placeholder.unparsed(PLAYER, _guest.getName()),
                Placeholder.component("reason", reason(_leader, _refusal)));
    }

    void invite(Player _leader, Player _guest, Nest _nest, Runnable _onClick)
    {
        ClickEvent click = ClickEvent.callback(reader -> _onClick.run(), ClickCallback.Options.builder()
                .uses(ClickCallback.UNLIMITED_USES).lifetime(CLICK_LIFE).build());
        m_messages.info(_guest, NestMessage.INVITATION_RECEIVED, Placeholder.unparsed(PLAYER, _leader.getName()),
                NestTexts.name(_guest, _nest), Placeholder.styling("accept", click));
        m_messages.success(_leader, NestMessage.INVITATION_SENT, Placeholder.unparsed(PLAYER, _guest.getName()));
    }

    void alreadyInvited(Player _leader, Player _guest)
    {
        m_messages.error(_leader, NestMessage.INVITATION_PENDING, Placeholder.unparsed(PLAYER, _guest.getName()));
    }

    private Component reason(Audience _reader, Refusal _refusal)
    {
        return switch (_refusal)
        {
            case Refusal.Reason reason -> m_texts.of(_reader, reason);
            case Refusal.Waiting(Duration left) ->
                    m_texts.of(_reader, NestMessage.REFUSED_WAITING, m_texts.time(_reader, left));
            case Refusal.Condition(EntryCondition missing) -> switch (missing)
            {
                case EntryCondition.Level level -> m_texts.of(_reader, NestMessage.REFUSED_LEVEL,
                        Placeholders.number("level", level.minimum()));
                case EntryCondition.Item item -> m_texts.of(_reader, NestMessage.REFUSED_ITEM,
                        Placeholder.component("item", nameOf(item.item())));
            };
        };
    }

    private Component nameOf(String _item)
    {
        Optional<ItemStack> item = m_items.contains(_item) ? m_items.create(_item, 1)
                : Optional.ofNullable(Material.matchMaterial(_item)).map(ItemStack::of);
        return item.map(ItemStack::displayName).orElseGet(() -> Component.text(_item));
    }
}
