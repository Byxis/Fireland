package fr.byxis.fireland.economy.command;

import static fr.byxis.fireland.common.message.Placeholders.money;
import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /baltop command: the richest players, with the money of their bank.
 */
public class BalanceTopCommand implements CommandProvider
{
    private static final String PAGE = "page";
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
        m_ranking.read(ranking -> show(_sender, _page, ranking),
                () -> m_support.messages().error(_sender, EconomyMessage.UNAVAILABLE));
        return Command.SINGLE_SUCCESS;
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
                    Placeholder.unparsed("player", m_players.find(wealth.player()).map(KnownPlayer::name).orElse("?")),
                    money("total", wealth.total()), money("pocket", wealth.pocket()), money("bank", wealth.bank())));
        }
    }
}
