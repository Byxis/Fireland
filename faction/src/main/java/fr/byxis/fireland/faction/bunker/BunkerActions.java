package fr.byxis.fireland.faction.bunker;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Confirmation;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.IntUnaryOperator;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What a player can do with a bunker, from a command, a menu or a block: it is done or refused, and the player reads the
 * answer.
 */
public class BunkerActions
{
    private static final Set<MessageKey> WAITED = Set.of(BunkerRefusal.NOT_BUILT, BunkerRefusal.UNDER_WORKS);

    private final Factions m_factions;
    private final Bunkers m_bunkers;
    private final BunkerRules m_rules;
    private final Visits m_visits;
    private final BunkerWorks m_works;
    private final BunkerUpgrades m_upgrades;
    private final BunkerSkins m_skins;
    private final BunkerMachines m_machines;
    private final BunkerChests m_chests;
    private final FactionTexts m_texts;
    private final Messages m_messages;
    private final Confirmation m_confirmation;

    /**
     * Create the actions.
     *
     * @param _factions     the factions
     * @param _bunkers      the bunkers
     * @param _rules        the levels
     * @param _visits       who is inside
     * @param _works        builds a bunker before its first visit
     * @param _upgrades     sells the levels
     * @param _skins        changes the looks
     * @param _machines     gives what the machines made
     * @param _chests       the chests
     * @param _texts        the texts
     * @param _confirmation asks before an upgrade
     */
    public BunkerActions(Factions _factions, Bunkers _bunkers, BunkerRules _rules, Visits _visits, BunkerWorks _works,
            BunkerUpgrades _upgrades, BunkerSkins _skins, BunkerMachines _machines, BunkerChests _chests,
            FactionTexts _texts, Confirmation _confirmation)
    {
        this.m_factions = _factions;
        this.m_bunkers = _bunkers;
        this.m_rules = _rules;
        this.m_visits = _visits;
        this.m_works = _works;
        this.m_upgrades = _upgrades;
        this.m_skins = _skins;
        this.m_machines = _machines;
        this.m_chests = _chests;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
        this.m_confirmation = _confirmation;
    }

    /**
     * Enter the bunker of the player.
     *
     * @param _player the member
     */
    public void enter(Player _player)
    {
        m_factions.factionOf(_player.getUniqueId()).ifPresentOrElse(faction -> join(_player, faction),
                () -> refuse(_player, Refusal.NO_FACTION));
    }

    /**
     * Enter the bunker of a faction. If it is not built yet, or if it is under works, the player enters when it is ready.
     *
     * @param _player  the visitor or the member
     * @param _faction the faction
     */
    public void join(Player _player, Faction _faction)
    {
        Optional<MessageKey> refusal = m_visits.join(_player, _faction);
        if (refusal.filter(WAITED::contains).isPresent())
        {
            m_messages.info(_player, BunkerMessage.BUILDING);
            m_works.whenReady(_faction.id(), _player.getUniqueId(),
                    () -> joinAfterBuild(_player.getUniqueId(), _faction.id()));
        }
        else
        {
            answer(_player, refusal, m_rules.factionLevel());
        }
    }

    private void joinAfterBuild(UUID _uuid, int _faction)
    {
        Player player = Bukkit.getPlayer(_uuid);
        if (player != null)
        {
            m_factions.find(_faction).ifPresent(faction ->
                    answer(player, m_visits.join(player, faction), m_rules.factionLevel()));
        }
    }

    /**
     * Leave the bunker.
     *
     * @param _player the player
     */
    public void leave(Player _player)
    {
        answer(_player, m_visits.leave(_player), m_rules.factionLevel());
    }

    /**
     * Invite a visitor, who can click on the message to enter.
     *
     * @param _player who invites
     * @param _target who is invited
     */
    public void invite(Player _player, Player _target)
    {
        if (answer(_player, m_visits.invite(_player, _target), m_rules.factionLevel()))
        {
            Faction faction = m_visits.ownBunkerOf(_player).orElseThrow();
            m_messages.success(_player, BunkerMessage.INVITATION_SENT, m_texts.player(_target.getUniqueId()));
            m_messages.info(_target, BunkerMessage.INVITATION, m_texts.player(_player.getUniqueId()),
                    FactionTexts.faction(faction), joinLink(faction));
        }
    }

    /**
     * Invite a visitor for the staff.
     *
     * @param _sender  the staff
     * @param _faction the faction that owns the bunker
     * @param _target  who is invited, for one visit
     */
    public void inviteForStaff(CommandSender _sender, Faction _faction, Player _target)
    {
        if (answer(_sender, m_visits.inviteForStaff(_faction, _target), m_rules.factionLevel()))
        {
            m_messages.success(_sender, BunkerMessage.STAFF_INVITED, m_texts.player(_target.getUniqueId()),
                    FactionTexts.faction(_faction));
            m_messages.info(_target, BunkerMessage.STAFF_INVITATION, FactionTexts.faction(_faction), joinLink(_faction));
        }
    }

    private static TagResolver joinLink(Faction _faction)
    {
        return Placeholder.styling("join", ClickEvent.runCommand("/bunker join " + _faction.name()));
    }

    /**
     * Change the level of a bunker for the staff. Nobody pays.
     *
     * @param _sender  the staff
     * @param _faction the faction that owns the bunker
     * @param _level   gives the new level from the one of the bunker
     */
    public void changeLevelForStaff(CommandSender _sender, Faction _faction, IntUnaryOperator _level)
    {
        int level = _level.applyAsInt(m_bunkers.find(_faction.id()).map(Bunker::level).orElse(0));
        if (answer(_sender, m_upgrades.setLevel(_faction, level), m_rules.factionLevel()))
        {
            m_messages.success(_sender, BunkerMessage.STAFF_LEVEL, FactionTexts.faction(_faction),
                    number("level", level));
        }
    }

    /**
     * Buy the next level, after a confirmation that says the price.
     *
     * @param _player the leader
     */
    public void upgrade(Player _player)
    {
        Optional<BunkerLevel> next = m_visits.ownBunkerOf(_player).flatMap(faction -> m_bunkers.find(faction.id()))
                .flatMap(m_rules::nextLevelOf);
        int factionLevel = next.map(BunkerLevel::factionLevel).orElse(m_rules.factionLevel());
        if (answer(_player, m_upgrades.refuse(_player), factionLevel))
        {
            BunkerLevel level = next.orElseThrow();
            m_confirmation.ask(_player,
                    m_messages.text(_player, BunkerMessage.CONFIRM_UPGRADE, number("level", level.number())),
                    m_messages.text(_player, level.tokens() == 0
                            ? BunkerMessage.CONFIRM_PRICE : BunkerMessage.CONFIRM_PRICE_TOKENS,
                            number("price", level.money()), number("tokens", level.tokens())),
                    () -> m_upgrades.upgrade(_player,
                            refusal -> answer(_player, Optional.of(refusal), factionLevel)));
        }
    }

    /**
     * Change the look.
     *
     * @param _player the leader
     * @param _skin   the look
     */
    public void choose(Player _player, BunkerSkin _skin)
    {
        if (answer(_player, m_skins.choose(_player, _skin), m_rules.factionLevel()))
        {
            m_visits.ownBunkerOf(_player).ifPresent(faction -> m_texts.tellMembers(faction, BunkerMessage.SKIN_CHANGED,
                    reader -> Placeholder.unparsed("skin", _skin.nameFor(reader))));
        }
    }

    /**
     * Take what a machine made.
     *
     * @param _player  the member
     * @param _product what the machine makes
     */
    public void take(Player _player, Product _product)
    {
        answer(_player, m_machines.take(_player, _product, count -> m_messages.success(_player, BunkerMessage.TAKEN,
                number("count", count), Placeholder.component("item", m_machines.nameOf(_product)))), m_rules.factionLevel());
    }

    /**
     * Open a chest of the bunker where the player is. Visitors cannot.
     *
     * @param _player the member, or the staff
     * @param _number the number of the chest, from 1
     */
    public void openChest(Player _player, int _number)
    {
        answer(_player, refuseChest(_player, _number), m_rules.factionLevel());
    }

    private Optional<MessageKey> refuseChest(Player _player, int _number)
    {
        Optional<Bunker> bunker = m_visits.visitOf(_player).flatMap(visit -> m_bunkers.find(visit.faction()));
        if (bunker.isEmpty())
        {
            return Optional.of(BunkerRefusal.NOT_INSIDE);
        }
        if (!canUseChests(_player))
        {
            return Optional.of(BunkerRefusal.VISITOR);
        }
        if (_number > m_rules.levelOf(bunker.get()).chests())
        {
            return Optional.of(BunkerRefusal.CHEST_LOCKED);
        }
        return m_chests.open(_player, new ChestId(bunker.get().faction(), _number))
                ? Optional.empty()
                : Optional.of(BunkerRefusal.CHEST_UNREADABLE);
    }

    /**
     * Tell whether a player can open the chests of the bunker where they are.
     *
     * @param _player the player
     * @return true for a member and for the staff
     */
    public boolean canUseChests(Player _player)
    {
        return m_visits.ownBunkerOf(_player).isPresent() || _player.hasPermission(BunkerPermission.MANAGE.path());
    }

    /**
     * Tell a player why something is refused.
     *
     * @param _player  the player
     * @param _refusal the reason
     */
    public void refuse(Player _player, MessageKey _refusal)
    {
        answer(_player, Optional.of(_refusal), m_rules.factionLevel());
    }

    private boolean answer(CommandSender _reader, Optional<MessageKey> _refusal, int _factionLevel)
    {
        _refusal.ifPresent(refusal -> m_messages.error(_reader, refusal, TagResolver.resolver(
                number("level", _factionLevel), number("days", m_rules.skinDelay().toDays()))));
        return _refusal.isEmpty();
    }
}
