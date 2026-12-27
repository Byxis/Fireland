package fr.byxis.fireland.survival.remedy;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.SyringeListener;
import java.util.Optional;
import java.util.function.Predicate;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Use the remedies of the infection.
 */
public class RemedyListener extends SyringeListener<Remedy>
{
    private final Remedies m_remedies;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the remedies
     * @param _remedies applies them
     * @param _isKnown  tells a real player from a character of another plugin
     * @param _messages the texts
     */
    public RemedyListener(ItemCatalog _items, Remedies _remedies, Predicate<Player> _isKnown, Messages _messages)
    {
        super(_items, _isKnown, _messages);
        this.m_remedies = _remedies;
        this.m_messages = _messages;
    }

    @Override
    protected Optional<Remedy> find(String _item)
    {
        return Remedy.of(_item);
    }

    @Override
    protected boolean isHealing(Remedy _remedy, Player _player)
    {
        return m_remedies.isHealing(_remedy, _player);
    }

    @Override
    protected boolean isUseful(Remedy _remedy, Player _receiver)
    {
        return m_remedies.isUseful(_remedy, _receiver);
    }

    @Override
    protected MessageKey uselessMessage()
    {
        return SurvivalMessage.REMEDY_USELESS;
    }

    @Override
    protected void announce(Component _syringe, Player _giver, Player _receiver)
    {
        if (!_giver.equals(_receiver))
        {
            m_messages.info(_giver, SurvivalMessage.REMEDY_GIVEN, Placeholder.component("remedy", _syringe),
                    Placeholder.unparsed("player", _receiver.getName()));
            m_messages.info(_receiver, SurvivalMessage.REMEDY_RECEIVED, Placeholder.component("remedy", _syringe),
                    Placeholder.unparsed("player", _giver.getName()));
        }
    }

    @Override
    protected void apply(Remedy _remedy, Player _receiver)
    {
        m_remedies.apply(_remedy, _receiver);
        if (_remedy == Remedy.ANTIDOTE)
        {
            new PlayerDeedEvent(_receiver, Deed.USED_ANTIDOTE).callEvent();
        }
    }
}
