package fr.byxis.fireland.nest.expedition;

import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.message.Language;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.nest.NestMessage;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.reward.GivenReward;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

/**
 * Tells a group what happens, each member in their own language.
 */
public class GroupMessages
{
    private final Messages m_messages;

    /**
     * Create the service.
     *
     * @param _messages the texts
     */
    public GroupMessages(Messages _messages)
    {
        this.m_messages = _messages;
    }

    void welcome(Player _player, Nest _nest)
    {
        m_messages.success(_player, NestMessage.GROUP_WELCOME,
                Placeholder.unparsed("nest", _nest.name().in(Language.of(_player.locale()))));
    }

    void tell(Expedition _group, NestMessage _message, TagResolver... _placeholders)
    {
        m_messages.info(membersOf(_group), _message, _placeholders);
    }

    void tell(Expedition _group, NestMessage _message, Player _about)
    {
        tell(_group, _message, Placeholder.unparsed("player", _about.getName()));
    }

    void tellMinutes(Expedition _group, NestMessage _message, long _minutes)
    {
        tell(_group, _message, Placeholders.number("minutes", _minutes));
    }

    void reward(Player _player, GivenReward _reward)
    {
        if (_reward.tokens() > 0)
        {
            m_messages.success(_player, NestMessage.REWARD_TOKENS, Placeholders.number("tokens", _reward.tokens()));
        }
        if (_reward.item() != null)
        {
            m_messages.success(_player, NestMessage.REWARD_ITEM);
        }
        if (_reward.pet() != null)
        {
            m_messages.success(_player, NestMessage.REWARD_PET);
        }
        if (_reward.tokens() == 0 && _reward.item() == null && _reward.pet() == null)
        {
            m_messages.info(_player, NestMessage.REWARD_LATER);
        }
    }

    private static Audience membersOf(Expedition _group)
    {
        return Audience.audience(_group.members().stream().map(Bukkit::getPlayer).filter(player -> player != null).toList());
    }
}
