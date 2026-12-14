package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.money;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.Reason;
import fr.byxis.fireland.economy.wallet.PocketMoney;
import fr.byxis.fireland.economy.wallet.Purses;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.function.BinaryOperator;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;

/**
 * The /eco command: the staff and the vote plugin change the pocket money of a player.
 */
public class EcoCommand implements CommandProvider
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
    public EcoCommand(CommandSupport _support, PocketMoney _money)
    {
        this.m_support = _support;
        this.m_money = _money;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("eco")
                .requires(CommandSupport.requires(EconomyPermission.MONEY_MANAGE))
                .then(change("give", (balance, amount) -> amount))
                .then(change("take", (balance, amount) -> amount.negate()))
                .then(change("set", (balance, amount) -> amount.subtract(balance)))
                .build();
    }

    @Override
    public String description()
    {
        return "Change the money of a player";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("economy");
    }

    private LiteralArgumentBuilder<CommandSourceStack> change(String _name, BinaryOperator<BigDecimal> _difference)
    {
        return Commands.literal(_name)
                .then(CommandSupport.playerArgument()
                        .then(Commands.argument(AMOUNT, DoubleArgumentType.doubleArg(0, Purses.MAXIMUM.doubleValue()))
                                .executes(context -> run(context, _difference))));
    }

    private int run(CommandContext<CommandSourceStack> _context, BinaryOperator<BigDecimal> _difference)
    {
        BigDecimal amount = BigDecimal.valueOf(DoubleArgumentType.getDouble(_context, AMOUNT));
        m_support.findKnown(_context).ifPresent(player -> change(_context.getSource().getSender(), player,
                Purses.round(_difference.apply(m_money.balance(player.uuid()), amount))));
        return Command.SINGLE_SUCCESS;
    }

    private void change(CommandSender _sender, KnownPlayer _player, BigDecimal _difference)
    {
        if (!m_money.change(_player.uuid(), _difference, Reason.STAFF))
        {
            m_support.messages().error(_sender, EconomyMessage.MONEY_REFUSED,
                    Placeholder.unparsed(PLAYER, _player.name()));
            return;
        }
        m_support.messages().success(_sender, EconomyMessage.MONEY_CHANGED, Placeholder.unparsed(PLAYER, _player.name()),
                money(AMOUNT, m_money.balance(_player.uuid())));
        if (_difference.signum() > 0)
        {
            Optional.ofNullable(Bukkit.getPlayer(_player.uuid())).filter(player -> !player.equals(_sender))
                    .ifPresent(player -> m_support.messages().success(player, EconomyMessage.MONEY_GIVEN,
                            money(AMOUNT, _difference)));
        }
    }
}
