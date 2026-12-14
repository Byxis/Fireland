package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.money;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.PocketMoney;
import fr.byxis.fireland.economy.wallet.Purses;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.math.BigDecimal;
import java.util.List;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /pay command: a player sends money to another connected player.
 */
public class PayCommand implements CommandProvider
{
    private static final String AMOUNT = "amount";
    private static final String PLAYER = "player";
    private static final double MINIMUM = 1;

    private final CommandSupport m_support;
    private final PocketMoney m_money;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _money   the pocket money
     */
    public PayCommand(CommandSupport _support, PocketMoney _money)
    {
        this.m_support = _support;
        this.m_money = _money;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("pay")
                .requires(CommandSupport.requires(EconomyPermission.MONEY_PAY))
                .then(CommandSupport.playerArgument()
                        .then(Commands.argument(AMOUNT, DoubleArgumentType.doubleArg(MINIMUM,
                                        Purses.MAXIMUM.doubleValue()))
                                .executes(this::pay)))
                .build();
    }

    @Override
    public String description()
    {
        return "Send money to a player";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("payer");
    }

    private int pay(CommandContext<CommandSourceStack> _context)
    {
        BigDecimal amount = Purses.round(BigDecimal.valueOf(DoubleArgumentType.getDouble(_context, AMOUNT)));
        m_support.runForPlayer(_context, payer -> m_support.findConnected(_context)
                .ifPresent(receiver -> send(payer, receiver, amount)));
        return Command.SINGLE_SUCCESS;
    }

    private void send(Player _payer, Player _receiver, BigDecimal _amount)
    {
        if (_payer.equals(_receiver))
        {
            m_support.messages().error(_payer, EconomyMessage.MONEY_SELF);
        }
        else if (!m_money.pay(_payer, _amount, Reason.TRANSFER))
        {
            m_support.messages().error(_payer, EconomyMessage.MONEY_NOT_ENOUGH);
        }
        else if (!m_money.give(_receiver, _amount, Reason.TRANSFER))
        {
            m_money.give(_payer, _amount, Reason.REFUND);
            m_support.messages().error(_payer, EconomyMessage.MONEY_REFUSED,
                    Placeholder.unparsed(PLAYER, _receiver.getName()));
        }
        else
        {
            m_support.messages().success(_payer, EconomyMessage.MONEY_SENT, money(AMOUNT, _amount),
                    Placeholder.unparsed(PLAYER, _receiver.getName()));
            m_support.messages().success(_receiver, EconomyMessage.MONEY_RECEIVED, money(AMOUNT, _amount),
                    Placeholder.unparsed(PLAYER, _payer.getName()));
        }
    }
}
