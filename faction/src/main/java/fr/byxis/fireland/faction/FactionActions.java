package fr.byxis.fireland.faction;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.Messages;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What a player can do with a faction, from a command or from a menu: it is done or refused, and the player reads the answer.
 * What the members also have to know is told by the events.
 */
public class FactionActions
{
    private final Factions m_factions;
    private final Memberships m_memberships;
    private final Treasury m_treasury;
    private final FactionRules m_rules;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final Confirmation m_confirmation;

    /**
     * Create the actions.
     *
     * @param _factions     the factions
     * @param _memberships  the members
     * @param _treasury     the money
     * @param _rules        the prices and the limits
     * @param _texts        the texts
     * @param _confirmation asks before what cannot be undone
     */
    public FactionActions(Factions _factions, Memberships _memberships, Treasury _treasury, FactionRules _rules,
            FactionTexts _texts, Confirmation _confirmation)
    {
        this.m_factions = _factions;
        this.m_memberships = _memberships;
        this.m_treasury = _treasury;
        this.m_rules = _rules;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_confirmation = _confirmation;
    }

    /**
     * Create a faction.
     *
     * @param _player the player
     * @param _name   the name of the faction
     */
    public void create(Player _player, String _name)
    {
        answer(_player, m_memberships.create(_player, _name));
    }

    /**
     * Invite a player, who can click on the message to join.
     *
     * @param _player who invites
     * @param _target who is invited
     */
    public void invite(Player _player, Player _target)
    {
        if (answer(_player, m_memberships.invite(_player, _target)))
        {
            Faction faction = m_factions.factionOf(_player.getUniqueId()).orElseThrow();
            m_messages.success(_player, FactionMessage.INVITATION_SENT, m_texts.player(_target.getUniqueId()),
                    number("minutes", m_rules.invitation().toMinutes()));
            m_messages.info(_target, FactionMessage.INVITATION, m_texts.player(_player.getUniqueId()),
                    FactionTexts.faction(faction),
                    Placeholder.styling("join", ClickEvent.runCommand("/faction join " + faction.name())));
        }
    }

    /**
     * Join a faction.
     *
     * @param _player  the player
     * @param _faction the faction
     */
    public void join(Player _player, Faction _faction)
    {
        answer(_player, m_memberships.join(_player, _faction));
    }

    /**
     * Leave the faction.
     *
     * @param _player the player
     */
    public void leave(Player _player)
    {
        answer(_player, m_memberships.leave(_player));
    }

    /**
     * Kick a member.
     *
     * @param _player who kicks
     * @param _target the member, connected or not
     */
    public void kick(Player _player, UUID _target)
    {
        answer(_player, m_memberships.kick(_player, _target));
    }

    /**
     * Give the next role to a member. The leadership asks for a confirmation.
     *
     * @param _player the leader
     * @param _target the member, connected or not
     */
    public void promote(Player _player, UUID _target)
    {
        Optional<Faction> faction = m_factions.factionOf(_player.getUniqueId())
                .filter(found -> found.leader().equals(_player.getUniqueId()));
        if (faction.flatMap(found -> found.roleOf(_target)).filter(Role.MODERATOR::equals).isPresent())
        {
            m_confirmation.ask(_player,
                    m_messages.text(_player, FactionMessage.CONFIRM_LEADER, FactionTexts.faction(faction.get()),
                            m_texts.player(_target)),
                    m_messages.text(_player, FactionMessage.CONFIRM_LEADER_LOSS, m_texts.player(_target)),
                    () -> changeRole(_player, _target, Role.LEADER), () ->
                    {
                    });
            return;
        }
        changeRole(_player, _target, Role.MODERATOR);
    }

    /**
     * Make a moderator a simple member again.
     *
     * @param _player the leader
     * @param _target the moderator, connected or not
     */
    public void demote(Player _player, UUID _target)
    {
        changeRole(_player, _target, Role.MEMBER);
    }

    /**
     * End the faction, after a confirmation that lists what is lost.
     *
     * @param _player the leader
     */
    public void disband(Player _player)
    {
        disband(_player, () ->
        {
        });
    }

    /**
     * End the faction from a menu, after a confirmation that lists what is lost.
     *
     * @param _player the leader
     * @param _back   opens the menu again if they refuse
     */
    public void disband(Player _player, Runnable _back)
    {
        if (!answer(_player, m_memberships.refuseDisband(_player)))
        {
            return;
        }
        confirmDisband(_player, m_factions.factionOf(_player.getUniqueId()).orElseThrow(),
                () -> answer(_player, m_memberships.disband(_player)), _back);
    }

    /**
     * List what is lost with a faction, and ask before it ends.
     *
     * @param _player  who ends it, the leader or the staff
     * @param _faction the faction
     * @param _action  runs if the player accepts
     * @param _refusal runs if the player refuses
     */
    public void confirmDisband(Player _player, Faction _faction, Runnable _action, Runnable _refusal)
    {
        m_confirmation.ask(_player,
                m_messages.text(_player, FactionMessage.CONFIRM_DISBAND, FactionTexts.faction(_faction)),
                m_messages.text(_player, FactionMessage.CONFIRM_DISBAND_LOSS,
                        number("members", _faction.members().size()), number("money", _faction.money())), _action, _refusal);
    }

    /**
     * Move money from the pocket to the treasury.
     *
     * @param _player the member
     * @param _amount the money, at least 1
     */
    public void deposit(Player _player, int _amount)
    {
        int fitting = m_factions.factionOf(_player.getUniqueId())
                .map(faction -> m_treasury.fitting(faction, _amount)).orElse(0);
        if (answer(_player, m_treasury.deposit(_player, _amount)))
        {
            tellMoney(_player, FactionMessage.MONEY_DEPOSITED, fitting);
        }
    }

    /**
     * Move money from the treasury to the pocket.
     *
     * @param _player the leader
     * @param _amount the money, at least 1
     */
    public void withdraw(Player _player, int _amount)
    {
        if (answer(_player, m_treasury.withdraw(_player, _amount)))
        {
            tellMoney(_player, FactionMessage.MONEY_WITHDRAWN, _amount);
        }
    }

    /**
     * Buy the next level.
     *
     * @param _player the leader
     */
    public void upgrade(Player _player)
    {
        answer(_player, m_treasury.upgrade(_player));
    }

    /**
     * Buy a perk.
     *
     * @param _player the leader
     * @param _perk   the perk
     */
    public void buy(Player _player, Perk _perk)
    {
        answer(_player, m_treasury.buy(_player, _perk));
    }

    /**
     * Write to the private chat of the faction, if it owns it.
     *
     * @param _player  the member
     * @param _message what they write
     */
    public void chat(Player _player, String _message)
    {
        Optional<Faction> faction = m_factions.factionOf(_player.getUniqueId());
        if (faction.filter(found -> found.owns(Perk.FACTION_CHAT)).isPresent())
        {
            m_texts.chat(faction.get(), _player.getName(), _message);
        }
        else
        {
            answer(_player, Optional.of(faction.isEmpty() ? Refusal.NO_FACTION : Refusal.PERK_MISSING));
        }
    }

    /**
     * Turn the friendly fire on or off.
     *
     * @param _player the leader
     */
    public void toggleFriendlyFire(Player _player)
    {
        answer(_player, m_treasury.toggleFriendlyFire(_player));
    }

    /**
     * Change the name.
     *
     * @param _player the leader
     * @param _name   the new name
     */
    public void rename(Player _player, String _name)
    {
        answer(_player, m_treasury.rename(_player, _name));
    }

    /**
     * Change the color.
     *
     * @param _player the leader
     * @param _color  the new color
     */
    public void recolor(Player _player, FactionColor _color)
    {
        answer(_player, m_treasury.recolor(_player, _color));
    }

    /**
     * Get the factions that a player can join.
     *
     * @param _player the player
     * @return the factions
     */
    public List<Faction> invitationsOf(Player _player)
    {
        return m_memberships.invitationsOf(_player.getUniqueId());
    }

    /**
     * Tell why something is refused.
     *
     * @param _reader  who asked
     * @param _refusal the reason, or empty if it was done
     * @return true if it was done
     */
    public boolean answer(CommandSender _reader, Optional<Refusal> _refusal)
    {
        _refusal.ifPresent(refusal -> m_messages.error(_reader, refusal, number("level", m_rules.playerLevel())));
        return _refusal.isEmpty();
    }

    /**
     * Tell the members the role of one of them.
     *
     * @param _player the member
     */
    public void tellRole(UUID _player)
    {
        Faction faction = m_factions.factionOf(_player).orElseThrow();
        RoleName role = new RoleName(faction.roleOf(_player).orElseThrow());
        m_texts.tellMembers(faction, FactionMessage.MEMBER_ROLE, reader -> TagResolver.resolver(
                m_texts.player(_player), Placeholder.component("role", m_messages.text(reader, role))));
    }

    private void changeRole(Player _player, UUID _target, Role _role)
    {
        Optional<Refusal> refusal = _role == Role.LEADER
                ? m_memberships.giveLeadership(_player, _target)
                : m_memberships.changeRole(_player, _target, _role);
        if (answer(_player, refusal))
        {
            tellRole(_target);
        }
    }

    private void tellMoney(Player _player, FactionMessage _key, int _amount)
    {
        Faction faction = m_factions.factionOf(_player.getUniqueId()).orElseThrow();
        m_messages.success(_player, _key, number("amount", _amount), number("money", faction.money()),
                number("maximum", m_rules.levelOf(faction).money()));
    }
}
