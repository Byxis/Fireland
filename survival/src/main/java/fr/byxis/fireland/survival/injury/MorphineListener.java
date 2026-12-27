package fr.byxis.fireland.survival.injury;

import fr.byxis.fireland.common.event.Deed;
import fr.byxis.fireland.common.event.PlayerDeedEvent;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.items.ItemCatalog;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.effect.SyringeListener;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * Heal a leg with a syringe of morphine.
 */
public class MorphineListener extends SyringeListener<String>
{
    private static final String MORPHINE = "morphine_syringe";

    private final Injuries m_injuries;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _items    recognizes the morphine
     * @param _injuries heals the legs
     * @param _messages the texts
     */
    public MorphineListener(ItemCatalog _items, Injuries _injuries, Messages _messages)
    {
        super(_items, player -> _injuries.isKnown(player.getUniqueId()), _messages);
        this.m_injuries = _injuries;
        this.m_messages = _messages;
    }

    @Override
    protected Optional<String> find(String _item)
    {
        return Optional.of(_item).filter(MORPHINE::equals);
    }

    @Override
    protected boolean isHealing(String _morphine, Player _player)
    {
        return m_injuries.isLegBroken(_player.getUniqueId());
    }

    @Override
    protected boolean isUseful(String _morphine, Player _receiver)
    {
        return isHealing(_morphine, _receiver);
    }

    @Override
    protected MessageKey uselessMessage()
    {
        return SurvivalMessage.LEG_NOT_BROKEN;
    }

    @Override
    protected void announce(Component _syringe, Player _giver, Player _receiver)
    {
        if (_giver.equals(_receiver))
        {
            m_messages.success(_receiver, SurvivalMessage.LEG_HEALED);
            return;
        }
        m_messages.success(_giver, SurvivalMessage.FRIEND_HEALED, Placeholder.unparsed("player", _receiver.getName()));
        m_messages.success(_receiver, SurvivalMessage.HEALED_BY_FRIEND, Placeholder.unparsed("player", _giver.getName()));
    }

    @Override
    protected void apply(String _morphine, Player _receiver)
    {
        m_injuries.heal(_receiver);
        new PlayerDeedEvent(_receiver, Deed.USED_MORPHINE).callEvent();
    }
}
