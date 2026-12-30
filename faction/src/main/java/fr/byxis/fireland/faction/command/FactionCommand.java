package fr.byxis.fireland.faction.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionActions;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionRules;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Memberships;
import fr.byxis.fireland.faction.Perk;
import fr.byxis.fireland.faction.Treasury;
import fr.byxis.fireland.faction.menu.FactionMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /faction command.
 */
public class FactionCommand implements CommandProvider
{
    private static final String NAME = "name";
    private static final String AMOUNT = "amount";
    private static final String PAGE = "page";
    private static final String PERK = "perk";
    private static final String MESSAGE = "message";

    private final CommandSupport m_support;
    private final Factions m_factions;
    private final FactionActions m_actions;
    private final FactionMenu m_menu;
    private final FactionTexts m_texts;
    private final FactionArguments m_arguments;
    private final FactionInformation m_information;
    private final FactionStaffCommand m_staff;

    /**
     * Create the command.
     *
     * @param _support     what the commands share
     * @param _factions    the factions
     * @param _memberships the members, for the staff
     * @param _treasury    the money and the levels, for the staff
     * @param _rules       the prices and the limits
     * @param _actions     what the players do
     * @param _menu        the menu of a faction
     * @param _texts       the texts
     */
    public FactionCommand(CommandSupport _support, Factions _factions, Memberships _memberships, Treasury _treasury,
            FactionRules _rules, FactionActions _actions, FactionMenu _menu, FactionTexts _texts)
    {
        this.m_support = _support;
        this.m_factions = _factions;
        this.m_actions = _actions;
        this.m_menu = _menu;
        this.m_texts = _texts;
        this.m_arguments = new FactionArguments(_factions, _support.messages());
        this.m_information = new FactionInformation(_factions, _rules, _texts);
        this.m_staff = new FactionStaffCommand(_support, _factions, _memberships, _treasury, _actions,
                m_arguments);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("faction")
                .requires(CommandSupport.requires(FactionPermission.USE, FactionPermission.MANAGE))
                .executes(context -> run(context, m_menu::open))
                .then(Commands.literal("info").then(m_arguments.faction(source -> m_factions.all())
                        .executes(context -> withFaction(context,
                                faction -> m_information.describe(context.getSource().getSender(), faction)))))
                .then(Commands.literal("list").executes(context -> list(context, 1))
                        .then(Commands.argument(PAGE, IntegerArgumentType.integer(1)).executes(context ->
                                list(context, IntegerArgumentType.getInteger(context, PAGE)))))
                .then(named("create", m_actions::create))
                .then(Commands.literal("invite").then(CommandSupport.playerArgument()
                        .executes(context -> run(context, player -> m_support.findConnected(context)
                                .ifPresent(target -> m_actions.invite(player, target))))))
                .then(Commands.literal("join").then(m_arguments.faction(this::invitations)
                        .executes(context -> run(context, player -> m_arguments.find(context)
                                .ifPresent(faction -> m_actions.join(player, faction))))))
                .then(Commands.literal("chat").then(Commands.argument(MESSAGE, StringArgumentType.greedyString())
                        .executes(context -> run(context, player ->
                                m_actions.chat(player, StringArgumentType.getString(context, MESSAGE))))))
                .then(Commands.literal("leave").executes(context -> run(context, m_actions::leave)))
                .then(member("kick", m_actions::kick))
                .then(member("promote", m_actions::promote))
                .then(member("demote", m_actions::demote))
                .then(named("rename", m_actions::rename))
                .then(Commands.literal("disband").executes(context -> run(context, m_actions::disband)))
                .then(money("deposit", m_actions::deposit))
                .then(money("withdraw", m_actions::withdraw))
                .then(Commands.literal("upgrade").executes(context -> run(context, m_actions::upgrade)))
                .then(Commands.literal("perk").then(Commands.argument(PERK, StringArgumentType.word())
                        .suggests(FactionArguments.suggest(
                                source -> Arrays.stream(Perk.values()).map(Perk::id).toList()))
                        .executes(context -> run(context, player -> buy(player,
                                StringArgumentType.getString(context, PERK))))))
                .then(m_staff.build())
                .build();
    }

    @Override
    public String description()
    {
        return "Manage your faction";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("f", "fac");
    }

    private LiteralArgumentBuilder<CommandSourceStack> named(String _name, BiConsumer<Player, String> _action)
    {
        return Commands.literal(_name).then(Commands.argument(NAME, StringArgumentType.greedyString())
                .executes(context -> run(context,
                        player -> _action.accept(player, StringArgumentType.getString(context, NAME)))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> member(String _name, BiConsumer<Player, UUID> _action)
    {
        return Commands.literal(_name).then(CommandSupport.playerArgument()
                .suggests(FactionArguments.suggest(this::memberNames))
                .executes(context -> run(context, player -> m_support.findKnown(context)
                        .ifPresent(target -> _action.accept(player, target.uuid())))));
    }

    private LiteralArgumentBuilder<CommandSourceStack> money(String _name, BiConsumer<Player, Integer> _action)
    {
        return Commands.literal(_name).then(Commands.argument(AMOUNT, IntegerArgumentType.integer(1))
                .executes(context -> run(context,
                        player -> _action.accept(player, IntegerArgumentType.getInteger(context, AMOUNT)))));
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }

    private int withFaction(CommandContext<CommandSourceStack> _context, Consumer<Faction> _action)
    {
        m_arguments.find(_context).ifPresent(_action);
        return Command.SINGLE_SUCCESS;
    }

    private int list(CommandContext<CommandSourceStack> _context, int _page)
    {
        m_information.list(_context.getSource().getSender(), _page);
        return Command.SINGLE_SUCCESS;
    }

    private void buy(Player _player, String _perk)
    {
        Perk.find(_perk).ifPresentOrElse(perk -> m_actions.buy(_player, perk), () -> m_support.messages()
                .error(_player, FactionMessage.UNKNOWN_PERK, Placeholder.unparsed(NAME, _perk)));
    }

    private Collection<Faction> invitations(CommandSourceStack _source)
    {
        return _source.getSender() instanceof Player player ? m_actions.invitationsOf(player) : List.of();
    }

    private Collection<String> memberNames(CommandSourceStack _source)
    {
        return _source.getSender() instanceof Player player
                ? m_factions.membersOf(player.getUniqueId()).stream().map(m_texts::nameOf).toList()
                : List.of();
    }
}
