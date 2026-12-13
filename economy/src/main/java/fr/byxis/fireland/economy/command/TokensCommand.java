package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.token.PaymentResult;
import fr.byxis.fireland.economy.token.Tokens;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Nullable;

/**
 * The /tokens command. A change that makes the balance negative must be confirmed.
 */
public class TokensCommand implements CommandProvider
{
    private static final String AMOUNT = "amount";
    private static final String CONFIRM = "confirm";

    private final CommandSupport m_support;
    private final Tokens m_tokens;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _tokens  the tokens
     */
    public TokensCommand(CommandSupport _support, Tokens _tokens)
    {
        this.m_support = _support;
        this.m_tokens = _tokens;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("tokens")
                .requires(CommandSupport.requires(EconomyPermission.TOKENS_VIEW, EconomyPermission.TOKENS_MANAGE))
                .executes(this::showBalance)
                .then(change("give", 1, (player, amount, author, isConfirmed, answer) ->
                        m_tokens.adjust(player, amount, author, true, answer)))
                .then(change("take", 1, (player, amount, author, isConfirmed, answer) ->
                        m_tokens.adjust(player, -amount, author, isConfirmed, answer)))
                .then(change("set", Integer.MIN_VALUE, this::replace))
                .build();
    }

    @Override
    public String description()
    {
        return "Show your tokens, or change the ones of a player";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("jeton", "jetons", "jt");
    }

    private int showBalance(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> m_tokens.balance(player.getUniqueId()).ifPresentOrElse(
                balance -> m_support.messages().info(player, EconomyMessage.TOKENS_BALANCE, number(AMOUNT, balance)),
                () -> m_support.messages().error(player, EconomyMessage.TOKENS_UNAVAILABLE)));
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> change(String _name, int _minimum, Change _change)
    {
        return Commands.literal(_name)
                .requires(CommandSupport.requires(EconomyPermission.TOKENS_MANAGE))
                .then(CommandSupport.playerArgument()
                        .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(_minimum))
                                .executes(context -> run(context, _name, _change, false))
                                .then(Commands.literal(CONFIRM)
                                        .executes(context -> run(context, _name, _change, true)))));
    }

    private int run(CommandContext<CommandSourceStack> _context, String _name, Change _change, boolean _isConfirmed)
    {
        CommandSender sender = _context.getSource().getSender();
        int amount = IntegerArgumentType.getInteger(_context, AMOUNT);
        m_support.findKnown(_context).ifPresent(player ->
        {
            String confirmation = "/tokens " + _name + " " + player.name() + " " + amount + " " + CONFIRM;
            _change.apply(player.uuid(), amount, CommandSupport.author(sender), _isConfirmed,
                    result -> answer(sender, player, confirmation, result));
        });
        return Command.SINGLE_SUCCESS;
    }

    private void replace(UUID _player, int _amount, @Nullable UUID _author, boolean _isConfirmed,
            Consumer<PaymentResult> _answer)
    {
        if (_amount < 0 && !_isConfirmed)
        {
            _answer.accept(PaymentResult.Refused.NOT_ENOUGH);
            return;
        }
        m_tokens.replaceBalance(_player, _amount, _author, _answer);
    }

    private void answer(CommandSender _sender, KnownPlayer _player, String _confirmation, PaymentResult _result)
    {
        switch (_result)
        {
            case PaymentResult.Paid paid -> m_support.messages().success(_sender, EconomyMessage.TOKENS_CHANGED,
                    Placeholder.unparsed("player", _player.name()),
                    number(AMOUNT, paid.invoice().balanceAfter()),
                    number("number", paid.invoice().number()));
            case PaymentResult.Refused.NOT_ENOUGH -> m_support.messages().error(_sender, EconomyMessage.TOKENS_CONFIRM,
                    Placeholder.unparsed("player", _player.name()),
                    Placeholder.unparsed("command", _confirmation),
                    Placeholder.styling("confirm", ClickEvent.runCommand(_confirmation)));
            case PaymentResult.Refused.UNCHANGED -> m_support.messages().info(_sender, EconomyMessage.TOKENS_UNCHANGED,
                    Placeholder.unparsed("player", _player.name()));
            case PaymentResult.Refused.UNAVAILABLE ->
                m_support.messages().error(_sender, EconomyMessage.UNAVAILABLE);
        }
    }

    /**
     * One way to change the tokens of a player.
     */
    @FunctionalInterface
    private interface Change
    {
        void apply(UUID _player, int _amount, @Nullable UUID _author, boolean _isConfirmed,
                Consumer<PaymentResult> _answer);
    }
}
