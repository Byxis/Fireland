package fr.byxis.fireland.faction.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.faction.Faction;
import fr.byxis.fireland.faction.FactionActions;
import fr.byxis.fireland.faction.FactionMessage;
import fr.byxis.fireland.faction.FactionPermission;
import fr.byxis.fireland.faction.FactionTexts;
import fr.byxis.fireland.faction.Factions;
import fr.byxis.fireland.faction.Memberships;
import fr.byxis.fireland.faction.Refusal;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The part of the /faction command that helps a faction without its leader. The console can use it.
 */
class FactionStaffCommand
{
    private final CommandSupport m_support;
    private final Factions m_factions;
    private final Memberships m_memberships;
    private final FactionActions m_actions;
    private final FactionArguments m_arguments;

    /**
     * Create the command.
     *
     * @param _support     what the commands share
     * @param _factions    the factions
     * @param _memberships the members
     * @param _actions     answers the sender
     * @param _arguments   names a faction
     */
    FactionStaffCommand(CommandSupport _support, Factions _factions, Memberships _memberships, FactionActions _actions,
            FactionArguments _arguments)
    {
        this.m_support = _support;
        this.m_factions = _factions;
        this.m_memberships = _memberships;
        this.m_actions = _actions;
        this.m_arguments = _arguments;
    }

    /**
     * Build the command.
     *
     * @return the part that starts with {@code admin}
     */
    LiteralArgumentBuilder<CommandSourceStack> build()
    {
        return Commands.literal("admin")
                .requires(CommandSupport.requires(FactionPermission.MANAGE))
                .then(Commands.literal("add").then(CommandSupport.playerArgument()
                        .then(m_arguments.faction(source -> m_factions.all()).executes(context ->
                        {
                            m_arguments.find(context).ifPresent(faction -> change(context,
                                    player -> m_memberships.add(player, faction)));
                            return Command.SINGLE_SUCCESS;
                        }))))
                .then(Commands.literal("kick").then(CommandSupport.playerArgument()
                        .executes(context -> change(context, m_memberships::kick))))
                .then(Commands.literal("promote").then(CommandSupport.playerArgument()
                        .executes(context -> change(context, this::appoint))))
                .then(Commands.literal("disband").then(m_arguments.faction(source -> m_factions.all())
                        .executes(this::askDisband)));
    }

    private int change(CommandContext<CommandSourceStack> _context, Function<UUID, Optional<Refusal>> _change)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<KnownPlayer> player = m_support.findKnown(_context);
        if (player.isPresent())
        {
            UUID uuid = player.get().uuid();
            Optional<Faction> before = m_factions.factionOf(uuid);
            if (m_actions.answer(sender, _change.apply(uuid)))
            {
                tellDone(sender, before.or(() -> m_factions.factionOf(uuid)).orElseThrow());
            }
        }
        return Command.SINGLE_SUCCESS;
    }

    private Optional<Refusal> appoint(UUID _player)
    {
        Optional<Refusal> refusal = m_memberships.appoint(_player);
        if (refusal.isEmpty())
        {
            m_actions.tellRole(_player);
        }
        return refusal;
    }

    private int askDisband(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        m_arguments.find(_context).ifPresent(faction ->
        {
            if (sender instanceof Player player)
            {
                m_actions.confirmDisband(player, faction, () -> disband(sender, faction.id()));
            }
            else
            {
                disband(sender, faction.id());
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void disband(CommandSender _sender, int _faction)
    {
        m_factions.find(_faction).ifPresent(faction ->
        {
            m_memberships.disband(faction);
            tellDone(_sender, faction);
        });
    }

    private void tellDone(CommandSender _sender, Faction _faction)
    {
        m_support.messages().success(_sender, FactionMessage.STAFF_DONE, FactionTexts.faction(_faction));
    }
}
