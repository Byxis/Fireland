package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.bank.Bank;
import fr.byxis.fireland.economy.bank.BankAccount;
import fr.byxis.fireland.economy.bank.BankInspection;
import fr.byxis.fireland.economy.bank.BankLevel;
import fr.byxis.fireland.economy.bank.BankMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /bank command, for the staff and for the bankers of the world. The players go to a banker.
 */
public class BankCommand implements CommandProvider
{
    private static final String VALUE = "value";

    private final CommandSupport m_support;
    private final Bank m_bank;
    private final BankMenu m_menu;
    private final BankInspection m_inspection;
    private final Logger m_logger;

    /**
     * Create the command.
     *
     * @param _support    what the commands share
     * @param _bank       the money and the levels
     * @param _menu       the menu of a bank
     * @param _inspection the view of the staff
     * @param _logger     where the changes of the staff are written
     */
    public BankCommand(CommandSupport _support, Bank _bank, BankMenu _menu, BankInspection _inspection, Logger _logger)
    {
        this.m_support = _support;
        this.m_bank = _bank;
        this.m_menu = _menu;
        this.m_inspection = _inspection;
        this.m_logger = _logger;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("bank")
                .requires(CommandSupport.requires(EconomyPermission.BANK_OPEN, EconomyPermission.BANK_SEE,
                        EconomyPermission.BANK_SET))
                .executes(this::openOwn)
                .then(Commands.literal("open")
                        .requires(CommandSupport.requires(EconomyPermission.BANK_OPEN))
                        .then(CommandSupport.playerArgument().executes(this::openFor)))
                .then(Commands.literal("see")
                        .requires(CommandSupport.requires(EconomyPermission.BANK_SEE))
                        .then(CommandSupport.playerArgument().executes(this::see)))
                .then(Commands.literal("set")
                        .requires(CommandSupport.requires(EconomyPermission.BANK_SET))
                        .then(set("money", Integer.MAX_VALUE, m_bank::replaceMoney))
                        .then(set("upgrade", BankLevel.MAXIMUM, m_bank::replaceLevel)))
                .build();
    }

    @Override
    public String description()
    {
        return "Open, read or change a bank";
    }

    private int openOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player ->
        {
            if (EconomyPermission.BANK_OPEN.isGivenTo(player))
            {
                m_menu.open(player);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private int openFor(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(m_menu::open);
        return Command.SINGLE_SUCCESS;
    }

    private int see(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, viewer ->
                m_support.findKnown(_context).ifPresent(owner -> m_inspection.open(viewer, owner)));
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> set(String _name, int _maximum, Change _change)
    {
        return Commands.literal(_name).then(CommandSupport.playerArgument()
                .then(Commands.argument(VALUE, IntegerArgumentType.integer(0, _maximum)).executes(context ->
                {
                    m_support.findConnected(context).ifPresent(player -> change(context, _name, _change, player));
                    return Command.SINGLE_SUCCESS;
                })));
    }

    private void change(CommandContext<CommandSourceStack> _context, String _name, Change _change, Player _player)
    {
        CommandSender sender = _context.getSource().getSender();
        BankAccount before = m_bank.account(_player);
        _change.apply(_player, IntegerArgumentType.getInteger(_context, VALUE));
        BankAccount after = m_bank.account(_player);
        m_logger.log(Level.INFO, "{0} changed the {1} of the bank of {2}: {3} before, {4} after",
                new Object[] {sender.getName(), _name, _player.getName(), before, after});
        m_support.messages().success(sender, EconomyMessage.BANK_CHANGED,
                Placeholder.unparsed("player", _player.getName()),
                number("money", after.money()),
                number("level", after.level()));
    }

    /**
     * One value of the bank that the staff can change.
     */
    @FunctionalInterface
    private interface Change
    {
        void apply(Player _player, int _value);
    }
}
