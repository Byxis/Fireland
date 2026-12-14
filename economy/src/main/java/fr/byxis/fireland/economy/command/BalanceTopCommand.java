package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.money;
import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.player.KnownPlayer;
import fr.byxis.fireland.core.player.PlayerDirectory;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.bank.Wealth;
import fr.byxis.fireland.economy.bank.WealthRanking;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * The /baltop command: the richest players, with the money of their bank. The staff can hide a player from it.
 */
public class BalanceTopCommand implements CommandProvider
{
    private static final String PAGE = "page";
    private static final String PLAYER = "player";
    private static final int PAGE_SIZE = 10;

    private final CommandSupport m_support;
    private final WealthRanking m_ranking;
    private final PlayerDirectory m_players;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _ranking ranks the players
     * @param _players finds the names
     */
    public BalanceTopCommand(CommandSupport _support, WealthRanking _ranking, PlayerDirectory _players)
    {
        this.m_support = _support;
        this.m_ranking = _ranking;
        this.m_players = _players;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("baltop")
                .requires(CommandSupport.requires(EconomyPermission.MONEY_TOP))
                .executes(context -> show(context.getSource().getSender(), 1))
                .then(Commands.argument(PAGE, IntegerArgumentType.integer(1))
                        .executes(context -> show(context.getSource().getSender(),
                                IntegerArgumentType.getInteger(context, PAGE))))
                .then(change("hide", true))
                .then(change("show", false))
                .then(Commands.literal("hidden")
                        .requires(CommandSupport.requires(EconomyPermission.MONEY_HIDE))
                        .executes(context -> showHidden(context.getSource().getSender())))
                .build();
    }

    @Override
    public String description()
    {
        return "Show the richest players";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("balancetop", "moneytop");
    }

    private int show(CommandSender _sender, int _page)
    {
        m_ranking.read(ranking -> show(_sender, _page, ranking), () -> tellFailure(_sender));
        return Command.SINGLE_SUCCESS;
    }

    private LiteralArgumentBuilder<CommandSourceStack> change(String _name, boolean _isHidden)
    {
        return Commands.literal(_name)
                .requires(CommandSupport.requires(EconomyPermission.MONEY_HIDE))
                .then(CommandSupport.playerArgument().executes(context ->
                {
                    m_support.findKnown(context)
                            .ifPresent(player -> change(context.getSource().getSender(), player, _isHidden));
                    return Command.SINGLE_SUCCESS;
                }));
    }

    private void change(CommandSender _sender, KnownPlayer _player, boolean _isHidden)
    {
        TagResolver name = Placeholder.unparsed(PLAYER, _player.name());
        m_ranking.replaceHidden(_player.uuid(), _isHidden, isChanged ->
        {
            if (isChanged)
            {
                m_support.messages().success(_sender,
                        _isHidden ? EconomyMessage.MONEY_TOP_HIDE : EconomyMessage.MONEY_TOP_SHOW, name);
            }
            else
            {
                m_support.messages().info(_sender, EconomyMessage.MONEY_TOP_UNCHANGED, name);
            }
        }, () -> tellFailure(_sender));
    }

    private int showHidden(CommandSender _sender)
    {
        m_ranking.readHidden(players ->
        {
            if (players.isEmpty())
            {
                m_support.messages().info(_sender, EconomyMessage.MONEY_TOP_NOBODY);
                return;
            }
            String names = players.stream().map(this::name).sorted(String.CASE_INSENSITIVE_ORDER)
                    .collect(Collectors.joining(", "));
            m_support.messages().info(_sender, EconomyMessage.MONEY_TOP_HIDDEN, Placeholder.unparsed("players", names));
        }, () -> tellFailure(_sender));
        return Command.SINGLE_SUCCESS;
    }

    private void tellFailure(CommandSender _sender)
    {
        m_support.messages().error(_sender, EconomyMessage.UNAVAILABLE);
    }

    private String name(UUID _player)
    {
        return m_players.find(_player).map(KnownPlayer::name).orElse("?");
    }

    private void show(CommandSender _sender, int _page, List<Wealth> _ranking)
    {
        int pages = Math.max(1, Math.ceilDiv(_ranking.size(), PAGE_SIZE));
        int page = Math.min(_page, pages);
        BigDecimal total = _ranking.stream().map(Wealth::total).reduce(BigDecimal.ZERO, BigDecimal::add);
        m_support.messages().info(_sender, EconomyMessage.MONEY_TOP_TITLE, number(PAGE, page), number("pages", pages),
                money("total", total));
        int first = (page - 1) * PAGE_SIZE;
        for (int i = first; i < Math.min(first + PAGE_SIZE, _ranking.size()); i++)
        {
            Wealth wealth = _ranking.get(i);
            _sender.sendMessage(m_support.messages().text(_sender, EconomyMessage.MONEY_TOP_LINE, number("rank", i + 1),
                    Placeholder.unparsed(PLAYER, name(wealth.player())),
                    money("total", wealth.total()), money("pocket", wealth.pocket()), money("bank", wealth.bank())));
        }
    }
}
