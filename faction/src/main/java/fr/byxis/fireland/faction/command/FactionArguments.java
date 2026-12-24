package fr.byxis.fireland.faction.command;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionName;
import fr.byxis.fireland.faction.Factions;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.Optional;
import java.util.function.Function;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * The arguments that name a faction. They are the last ones of a command, because only the last argument accepts accents.
 */
public class FactionArguments
{
    private static final String FACTION = "faction";

    private final Factions m_factions;
    private final Messages m_messages;

    /**
     * Create the arguments.
     *
     * @param _factions the factions
     * @param _messages the texts
     */
    public FactionArguments(Factions _factions, Messages _messages)
    {
        this.m_factions = _factions;
        this.m_messages = _messages;
    }

    /**
     * Create the argument that names an existing faction.
     *
     * @param _suggested gives the factions to suggest
     * @return the argument
     */
    public RequiredArgumentBuilder<CommandSourceStack, String> faction(
            Function<CommandSourceStack, Collection<Faction>> _suggested)
    {
        return Commands.argument(FACTION, StringArgumentType.greedyString()).suggests(suggest(
                source -> _suggested.apply(source).stream().map(Faction::name).toList()));
    }

    /**
     * Suggest some names. The capitals and the accents do not matter.
     *
     * @param _names gives the names
     * @return the suggestions
     */
    public static SuggestionProvider<CommandSourceStack> suggest(Function<CommandSourceStack, Collection<String>> _names)
    {
        return (context, builder) ->
        {
            String typed = FactionName.keyOf(builder.getRemaining());
            _names.apply(context.getSource()).stream().filter(name -> FactionName.keyOf(name).startsWith(typed))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }

    /**
     * Find the named faction, or tell the sender that it does not exist.
     *
     * @param _context the typed command
     * @return the faction
     */
    public Optional<Faction> find(CommandContext<CommandSourceStack> _context)
    {
        String name = StringArgumentType.getString(_context, FACTION);
        Optional<Faction> faction = m_factions.findByName(name);
        if (faction.isEmpty())
        {
            m_messages.error(_context.getSource().getSender(), FactionMessage.UNKNOWN,
                    Placeholder.unparsed("name", name));
        }
        return faction;
    }
}
