package fr.byxis.fireland.faction.bunker.command;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Refusal;
import fr.byxis.fireland.faction.bunker.BunkerActions;
import fr.byxis.fireland.faction.bunker.BunkerMessage;
import fr.byxis.fireland.faction.bunker.BunkerPermission;
import fr.byxis.fireland.faction.bunker.BunkerPlace;
import fr.byxis.fireland.faction.bunker.Bunkers;
import fr.byxis.fireland.faction.bunker.Visits;
import fr.byxis.fireland.faction.command.FactionArguments;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Collection;
import java.util.List;
import java.util.function.IntBinaryOperator;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /bunker command.
 */
public class BunkerCommand implements CommandProvider
{
    private static final String LEVEL = "level";

    private final CommandSupport m_support;
    private final Factions m_factions;
    private final Bunkers m_bunkers;
    private final Visits m_visits;
    private final BunkerActions m_actions;
    private final FactionArguments m_arguments;

    /**
     * Create the command.
     *
     * @param _support  what the commands share
     * @param _factions the factions
     * @param _bunkers  the bunkers
     * @param _visits   who is inside
     * @param _actions  what the players do
     */
    public BunkerCommand(CommandSupport _support, Factions _factions, Bunkers _bunkers, Visits _visits,
            BunkerActions _actions)
    {
        this.m_support = _support;
        this.m_factions = _factions;
        this.m_bunkers = _bunkers;
        this.m_visits = _visits;
        this.m_actions = _actions;
        this.m_arguments = new FactionArguments(_factions, _support.messages());
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("bunker")
                .requires(CommandSupport.requires(FactionPermission.USE, BunkerPermission.MANAGE))
                .executes(context ->
                {
                    m_support.runForPlayer(context, m_actions::enter);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("join").then(m_arguments.faction(this::joinable).executes(context ->
                {
                    m_support.runForPlayer(context, player -> m_arguments.find(context)
                            .ifPresent(faction -> m_actions.join(player, faction)));
                    return Command.SINGLE_SUCCESS;
                })))
                .then(Commands.literal("invite").requires(CommandSupport.requires(BunkerPermission.MANAGE))
                        .then(CommandSupport.playerArgument().then(m_arguments.faction(source -> m_factions.all())
                                .executes(context ->
                                {
                                    m_support.findConnected(context).ifPresent(target -> m_arguments.find(context)
                                            .ifPresent(faction -> m_actions.inviteForStaff(
                                                    context.getSource().getSender(), faction, target)));
                                    return Command.SINGLE_SUCCESS;
                                }))))
                .then(Commands.literal("level").requires(CommandSupport.requires(BunkerPermission.MANAGE))
                        .then(level("set", (level, value) -> value))
                        .then(level("add", Integer::sum)))
                .then(Commands.literal("info").requires(CommandSupport.requires(BunkerPermission.MANAGE))
                        .executes(this::describeOwn)
                        .then(m_arguments.faction(source -> m_factions.all()).executes(context ->
                        {
                            m_arguments.find(context)
                                    .ifPresent(faction -> describe(context.getSource().getSender(), faction));
                            return Command.SINGLE_SUCCESS;
                        })))
                .build();
    }

    @Override
    public String description()
    {
        return "Enter the bunker of your faction";
    }

    private LiteralArgumentBuilder<CommandSourceStack> level(String _name, IntBinaryOperator _change)
    {
        return Commands.literal(_name).then(Commands.argument(LEVEL, IntegerArgumentType.integer(1))
                .then(m_arguments.faction(source -> m_factions.all()).executes(context ->
                {
                    int value = IntegerArgumentType.getInteger(context, LEVEL);
                    m_arguments.find(context).ifPresent(faction -> m_actions.changeLevelForStaff(
                            context.getSource().getSender(), faction, level -> _change.applyAsInt(level, value)));
                    return Command.SINGLE_SUCCESS;
                })));
    }

    private int describeOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> m_factions.factionOf(player.getUniqueId()).ifPresentOrElse(
                faction -> describe(player, faction), () -> m_support.messages().error(player, Refusal.NO_FACTION)));
        return Command.SINGLE_SUCCESS;
    }

    private void describe(CommandSender _reader, Faction _faction)
    {
        m_bunkers.find(_faction.id()).ifPresentOrElse(bunker ->
        {
            BunkerPlace place = BunkerPlace.of(bunker.place());
            m_support.messages().info(_reader, BunkerMessage.INFO, FactionTexts.faction(_faction),
                    number(LEVEL, bunker.level()), number("x", place.x()), number("z", place.z()),
                    Placeholder.unparsed("skin", bunker.skin()));
            List<Player> inside = m_visits.inside(_faction.id());
            m_support.messages().info(_reader, BunkerMessage.INFO_PLAYERS, number("count", inside.size()),
                    Placeholder.unparsed("players",
                            inside.stream().map(Player::getName).collect(Collectors.joining(", "))));
        }, () -> m_support.messages().info(_reader, BunkerMessage.INFO_NONE, FactionTexts.faction(_faction)));
    }

    private Collection<Faction> joinable(CommandSourceStack _source)
    {
        if (_source.getSender().hasPermission(BunkerPermission.MANAGE.path()))
        {
            return m_factions.all();
        }
        return _source.getSender() instanceof Player player ? m_visits.invitationsOf(player) : List.of();
    }
}
