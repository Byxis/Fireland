package fr.byxis.fireland.survival.infection;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.MessageKey;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /infection command: the staff infects or heals a connected player.
 */
public class InfectionCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final Infections m_infections;

    /**
     * Create the command.
     *
     * @param _support    what the commands share
     * @param _infections infects and heals the players
     */
    public InfectionCommand(CommandSupport _support, Infections _infections)
    {
        this.m_support = _support;
        this.m_infections = _infections;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        RequiredArgumentBuilder<CommandSourceStack, String> infected = CommandSupport.playerArgument();
        for (InfectionKind kind : InfectionKind.values())
        {
            infected.then(Commands.literal(kind.id()).executes(context -> give(context, kind)));
        }
        return Commands.literal("infection")
                .requires(CommandSupport.requires(SurvivalPermission.INFECTION_GIVE, SurvivalPermission.INFECTION_CURE))
                .then(Commands.literal("give")
                        .requires(CommandSupport.requires(SurvivalPermission.INFECTION_GIVE))
                        .then(infected))
                .then(Commands.literal("cure")
                        .requires(CommandSupport.requires(SurvivalPermission.INFECTION_CURE))
                        .then(CommandSupport.playerArgument().executes(this::cure)))
                .build();
    }

    @Override
    public String description()
    {
        return "Infect or heal a player";
    }

    private int give(CommandContext<CommandSourceStack> _context, InfectionKind _kind)
    {
        m_support.findConnected(_context).ifPresent(player ->
        {
            m_infections.infect(player, _kind);
            answer(_context, SurvivalMessage.INFECTION_GIVEN, player);
        });
        return Command.SINGLE_SUCCESS;
    }

    private int cure(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(player ->
        {
            if (m_infections.cure(player))
            {
                m_support.messages().success(player, SurvivalMessage.CURED);
                answer(_context, SurvivalMessage.INFECTION_REMOVED, player);
            }
            else
            {
                m_support.messages().error(_context.getSource().getSender(), SurvivalMessage.NOT_INFECTED,
                        Placeholder.unparsed("player", player.getName()));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private void answer(CommandContext<CommandSourceStack> _context, MessageKey _text, Player _player)
    {
        CommandSender sender = _context.getSource().getSender();
        m_support.messages().success(sender, _text, Placeholder.unparsed("player", _player.getName()));
    }
}
