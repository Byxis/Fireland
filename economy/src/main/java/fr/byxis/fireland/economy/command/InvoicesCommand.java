package fr.byxis.fireland.economy.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.token.InvoiceMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;

/**
 * The /invoices command, which opens the menu of the invoices.
 */
public class InvoicesCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final InvoiceMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _menu    the menu
     */
    public InvoicesCommand(CommandSupport _support, InvoiceMenu _menu)
    {
        this.m_support = _support;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("invoices")
                .requires(CommandSupport.requires(EconomyPermission.INVOICES_VIEW, EconomyPermission.INVOICES_OTHERS))
                .executes(this::openOwn)
                .then(CommandSupport.playerArgument()
                        .requires(CommandSupport.requires(EconomyPermission.INVOICES_OTHERS))
                        .executes(this::openOther))
                .build();
    }

    @Override
    public String description()
    {
        return "Show your invoices, or the ones of a player";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("facture", "factures");
    }

    private int openOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player ->
                m_menu.open(player, new KnownPlayer(player.getUniqueId(), player.getName())));
        return Command.SINGLE_SUCCESS;
    }

    private int openOther(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, viewer ->
                m_support.findKnown(_context).ifPresent(owner -> m_menu.open(viewer, owner)));
        return Command.SINGLE_SUCCESS;
    }
}
