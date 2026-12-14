package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.money;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.wallet.PocketMoney;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * The /balance command: the pocket money of a player.
 */
public class BalanceCommand implements CommandProvider
{
    private static final String AMOUNT = "amount";
    private static final String PLAYER = "player";

    private final CommandSupport m_support;
    private final PocketMoney m_money;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _money   the pocket money
     */
    public BalanceCommand(CommandSupport _support, PocketMoney _money)
    {
        this.m_support = _support;
        this.m_money = _money;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("balance")
                .requires(CommandSupport.requires(EconomyPermission.MONEY_VIEW, EconomyPermission.MONEY_OTHERS))
                .executes(this::showOwn)
                .then(CommandSupport.playerArgument()
                        .requires(CommandSupport.requires(EconomyPermission.MONEY_OTHERS))
                        .executes(this::showOther))
                .build();
    }

    @Override
    public String description()
    {
        return "Show your money";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("bal", "money", "solde");
    }

    private int showOwn(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> m_support.messages().info(player, EconomyMessage.MONEY_BALANCE,
                money(AMOUNT, m_money.balance(player))));
        return Command.SINGLE_SUCCESS;
    }

    private int showOther(CommandContext<CommandSourceStack> _context)
    {
        m_support.findKnown(_context).ifPresent(player -> m_support.messages().info(_context.getSource().getSender(),
                EconomyMessage.MONEY_BALANCE_OTHER, Placeholder.unparsed(PLAYER, player.name()),
                money(AMOUNT, m_money.balance(player.uuid()))));
        return Command.SINGLE_SUCCESS;
    }
}
