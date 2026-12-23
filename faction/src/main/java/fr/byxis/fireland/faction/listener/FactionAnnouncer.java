package fr.byxis.fireland.faction.listener;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.PerkText;
import fr.byxis.fireland.faction.event.FactionChangedEvent;
import fr.byxis.fireland.faction.event.FactionCreatedEvent;
import fr.byxis.fireland.faction.event.FactionDisbandedEvent;
import fr.byxis.fireland.faction.event.MemberJoinedEvent;
import fr.byxis.fireland.faction.event.MemberLeftEvent;
import fr.byxis.fireland.faction.event.PerkBoughtEvent;
import java.util.Optional;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Tell the players what happens to the factions: the whole server for a creation or an end, the members for the rest.
 */
public class FactionAnnouncer implements Listener
{
    private final Factions m_factions;
    private final FactionTexts m_texts;
    private final Messages m_messages;

    /**
     * Create the listener.
     *
     * @param _factions the factions
     * @param _texts    the texts
     */
    public FactionAnnouncer(Factions _factions, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
    }

    /**
     * Announce a new faction.
     *
     * @param _event the creation
     */
    @EventHandler
    public void onCreate(FactionCreatedEvent _event)
    {
        Faction faction = _event.getFaction();
        tellEveryone(FactionMessage.ANNOUNCE_CREATED, m_texts.player(faction.leader()), FactionTexts.faction(faction));
    }

    /**
     * Announce the end of a faction.
     *
     * @param _event the end
     */
    @EventHandler
    public void onDisband(FactionDisbandedEvent _event)
    {
        tellEveryone(FactionMessage.ANNOUNCE_DISBANDED, FactionTexts.faction(_event.getFaction()));
    }

    /**
     * Welcome a new member.
     *
     * @param _event the arrival
     */
    @EventHandler
    public void onMemberJoin(MemberJoinedEvent _event)
    {
        m_texts.tellMembers(_event.getFaction(), FactionMessage.MEMBER_JOINED, m_texts.player(_event.getPlayerId()),
                FactionTexts.faction(_event.getFaction()));
    }

    /**
     * Tell who left. The end of a faction is already announced to everyone.
     *
     * @param _event the departure
     */
    @EventHandler
    public void onMemberLeave(MemberLeftEvent _event)
    {
        if (_event.getReason() == MemberLeftEvent.Reason.DISBANDED)
        {
            return;
        }
        boolean isKicked = _event.getReason() == MemberLeftEvent.Reason.KICKED;
        m_texts.tellMembers(_event.getFaction(),
                isKicked ? FactionMessage.MEMBER_KICKED : FactionMessage.MEMBER_LEFT,
                m_texts.player(_event.getPlayerId()));
        Optional.ofNullable(Bukkit.getPlayer(_event.getPlayerId())).ifPresent(player -> m_messages.info(player,
                isKicked ? FactionMessage.YOU_KICKED : FactionMessage.YOU_LEFT,
                FactionTexts.faction(_event.getFaction())));
    }

    /**
     * Tell what the treasury bought.
     *
     * @param _event the purchase
     */
    @EventHandler
    public void onPerk(PerkBoughtEvent _event)
    {
        PerkText name = new PerkText(_event.getPerk(), PerkText.Part.NAME);
        m_texts.tellMembers(_event.getFaction(), FactionMessage.CHANGED_PERK,
                player -> Placeholder.component("perk", m_messages.text(player, name)));
    }

    /**
     * Tell what changed in a faction.
     *
     * @param _event the change
     */
    @EventHandler
    public void onChange(FactionChangedEvent _event)
    {
        Faction before = _event.getBefore();
        Faction faction = _event.getFaction();
        TagResolver name = FactionTexts.faction(faction);
        if (before.level() != faction.level())
        {
            m_texts.tellMembers(faction, FactionMessage.CHANGED_LEVEL, number("level", faction.level()));
        }
        if (!before.name().equals(faction.name()))
        {
            m_texts.tellMembers(faction, FactionMessage.CHANGED_NAME, name);
        }
        if (before.color() != faction.color())
        {
            m_texts.tellMembers(faction, FactionMessage.CHANGED_COLOR, name);
        }
        if (before.hasFriendlyFire() != faction.hasFriendlyFire())
        {
            m_texts.tellMembers(faction, faction.hasFriendlyFire()
                    ? FactionMessage.FRIENDLY_FIRE_ON : FactionMessage.FRIENDLY_FIRE_OFF);
        }
    }

    /**
     * Tell a player that they lost their faction while they were away.
     *
     * @param _event the connection
     */
    @EventHandler
    public void onJoin(PlayerJoinEvent _event)
    {
        m_factions.takeUnreadDepartures(_event.getPlayer().getUniqueId()).forEach(departure ->
                m_messages.info(_event.getPlayer(), FactionMessage.YOU_LEFT,
                        Placeholder.unparsed("faction", departure.name())));
    }

    private void tellEveryone(MessageKey _key, TagResolver... _values)
    {
        Bukkit.getOnlinePlayers().forEach(player -> m_messages.info(player, _key, _values));
    }
}
