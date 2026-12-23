package fr.byxis.fireland.faction.command;

import static fr.byxis.fireland.common.message.Placeholders.number;

import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionLevel;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Role;
import fr.byxis.fireland.faction.RoleName;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * Writes in the chat what everyone can know about the factions.
 */
class FactionInformation
{
    private static final int PAGE_SIZE = 5;
    private static final Comparator<Faction> ORDER = Comparator.comparingInt(Faction::level).reversed()
            .thenComparing(Faction::createdAt).thenComparing(Faction::id);

    private final Factions m_factions;
    private final FactionRules m_rules;
    private final FactionTexts m_texts;
    private final Messages m_messages;

    /**
     * Create the writer.
     *
     * @param _factions the factions
     * @param _rules    the prices and the limits
     * @param _texts    the texts
     */
    FactionInformation(Factions _factions, FactionRules _rules, FactionTexts _texts)
    {
        this.m_factions = _factions;
        this.m_rules = _rules;
        this.m_texts = _texts;
        this.m_messages = _texts.messages();
    }

    /**
     * Describe one faction.
     *
     * @param _reader  who asked
     * @param _faction the faction
     */
    void describe(CommandSender _reader, Faction _faction)
    {
        FactionLevel level = m_rules.levelOf(_faction);
        write(_reader, FactionMessage.INFO_TITLE, FactionTexts.faction(_faction), number("level", _faction.level()));
        write(_reader, FactionMessage.INFO_CREATED, FactionTexts.date(_faction.createdAt()));
        write(_reader, FactionMessage.INFO_MEMBERS, number("members", _faction.members().size()),
                number("maximum", level.members()));
        write(_reader, FactionMessage.INFO_MONEY, number("money", _faction.money()), number("maximum", level.money()));
        for (Role role : List.of(Role.LEADER, Role.MODERATOR, Role.MEMBER))
        {
            String players = _faction.sortedMembers().stream()
                    .filter(player -> _faction.members().get(player).role() == role)
                    .map(m_texts::nameOf).collect(Collectors.joining(", "));
            if (!players.isEmpty())
            {
                write(_reader, FactionMessage.INFO_ROLE, Placeholder.unparsed("players", players),
                        Placeholder.component("role", m_messages.text(_reader, new RoleName(role))));
            }
        }
    }

    /**
     * List the factions, from the highest level.
     *
     * @param _reader who asked
     * @param _page   the page, from 1. After the last one, the last one is shown
     */
    void list(CommandSender _reader, int _page)
    {
        List<Faction> factions = m_factions.all().stream().sorted(ORDER).toList();
        if (factions.isEmpty())
        {
            m_messages.info(_reader, FactionMessage.LIST_EMPTY);
            return;
        }
        int pages = Math.ceilDiv(factions.size(), PAGE_SIZE);
        int page = Math.min(_page, pages);
        int first = (page - 1) * PAGE_SIZE;
        write(_reader, FactionMessage.LIST_TITLE, number("page", page), number("pages", pages));
        for (int index = first; index < Math.min(first + PAGE_SIZE, factions.size()); index++)
        {
            Faction faction = factions.get(index);
            write(_reader, FactionMessage.LIST_LINE, number("rank", index + 1), number("level", faction.level()),
                    FactionTexts.faction(faction),
                    Placeholder.styling("info", ClickEvent.runCommand("/faction info " + faction.name())));
        }
        Component previous = page > 1 ? pageLink(_reader, FactionMessage.LIST_PREVIOUS, page - 1) : Component.empty();
        Component next = page < pages ? pageLink(_reader, FactionMessage.LIST_NEXT, page + 1) : Component.empty();
        if (pages > 1)
        {
            _reader.sendMessage(Component.textOfChildren(previous, Component.space(), next));
        }
    }

    private Component pageLink(CommandSender _reader, MessageKey _key, int _page)
    {
        return m_messages.text(_reader, _key).clickEvent(ClickEvent.runCommand("/faction list " + _page));
    }

    private void write(CommandSender _reader, MessageKey _key, TagResolver... _values)
    {
        _reader.sendMessage(m_messages.text(_reader, _key, _values));
    }
}
