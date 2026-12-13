package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.analytics.fact.FactRecorder;
import fr.byxis.fireland.analytics.fact.FactRepository;
import fr.byxis.fireland.analytics.fact.SubjectRank;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

/**
 * The subcommands of /stats that show numbers: count, top and flush.
 */
public class FactCommands
{
    private static final int RANKING_SIZE = 10;
    private static final String TYPE = "type";
    private static final String DAYS = "days";
    private static final String VERSION = "version";
    private static final String COUNT = "count";

    private final CommandSupport m_support;
    private final Messages m_messages;
    private final FactRecorder m_recorder;
    private final FactRepository m_repository;
    private final Clock m_clock;

    /**
     * Create the subcommands.
     *
     * @param _support    the texts and the background work
     * @param _recorder   the facts that are not written yet
     * @param _repository the stored facts
     * @param _clock      gives the current date
     */
    public FactCommands(CommandSupport _support, FactRecorder _recorder, FactRepository _repository, Clock _clock)
    {
        this.m_support = _support;
        this.m_messages = _support.messages();
        this.m_recorder = _recorder;
        this.m_repository = _repository;
        this.m_clock = _clock;
    }

    LiteralArgumentBuilder<CommandSourceStack> count()
    {
        return Commands.literal("count")
                .executes(context -> showCounts(context, CommandSupport.ALWAYS))
                .then(Commands.argument(DAYS, IntegerArgumentType.integer(1))
                        .executes(context -> showCounts(context, IntegerArgumentType.getInteger(context, DAYS))));
    }

    LiteralArgumentBuilder<CommandSourceStack> top()
    {
        return Commands.literal("top")
                .then(Commands.argument(TYPE, StringArgumentType.word())
                        .suggests(CommandSupport.suggest(CommandSupport.types().toList()))
                        .executes(context -> showRanking(context, CommandSupport.ALWAYS, Optional.empty()))
                        .then(Commands.argument(DAYS, IntegerArgumentType.integer(1))
                                .executes(context -> showRanking(context,
                                        IntegerArgumentType.getInteger(context, DAYS), Optional.empty()))
                                .then(Commands.argument(VERSION, StringArgumentType.word())
                                        .executes(context -> showRanking(context,
                                                IntegerArgumentType.getInteger(context, DAYS),
                                                Optional.of(StringArgumentType.getString(context, VERSION)))))));
    }

    LiteralArgumentBuilder<CommandSourceStack> flush()
    {
        return Commands.literal("flush").executes(this::flush);
    }

    private int showCounts(CommandContext<CommandSourceStack> _context, int _days)
    {
        CommandSender sender = _context.getSource().getSender();
        m_support.runInBackground(sender,
                () -> m_repository.countByType(CommandSupport.since(m_clock, _days)),
                counts -> sendCounts(sender, counts, _days));
        return Command.SINGLE_SUCCESS;
    }

    private void sendCounts(CommandSender _sender, Map<String, Long> _counts, int _days)
    {
        m_messages.info(_sender, AnalyticsMessage.COUNT_TITLE, period(_sender, _days));
        if (_counts.isEmpty())
        {
            _sender.sendMessage(m_messages.text(_sender, AnalyticsMessage.NO_DATA));
        }
        _counts.forEach((type, count) -> _sender.sendMessage(m_messages.text(_sender, AnalyticsMessage.COUNT_LINE,
                Placeholder.unparsed(TYPE, type), number(COUNT, count))));
        int pending = m_recorder.pending();
        if (pending > 0)
        {
            m_messages.info(_sender, AnalyticsMessage.COUNT_PENDING, number(COUNT, pending));
        }
    }

    private int showRanking(CommandContext<CommandSourceStack> _context, int _days, Optional<String> _version)
    {
        CommandSender sender = _context.getSource().getSender();
        Optional<String> type = m_support.findType(sender, StringArgumentType.getString(_context, TYPE));
        if (type.isEmpty())
        {
            return 0;
        }
        m_support.runInBackground(sender,
                () -> m_repository.rank(type.get(), CommandSupport.since(m_clock, _days), _version, RANKING_SIZE),
                ranking -> sendRanking(sender, type.get(), ranking, _days));
        return Command.SINGLE_SUCCESS;
    }

    private void sendRanking(CommandSender _sender, String _type, List<SubjectRank> _ranking, int _days)
    {
        m_messages.info(_sender, AnalyticsMessage.TOP_TITLE, Placeholder.unparsed(TYPE, _type), period(_sender, _days));
        if (_ranking.isEmpty())
        {
            _sender.sendMessage(m_messages.text(_sender, AnalyticsMessage.NO_DATA));
        }
        for (int i = 0; i < _ranking.size(); i++)
        {
            _sender.sendMessage(describe(_sender, i + 1, _ranking.get(i)));
        }
    }

    private Component describe(CommandSender _sender, int _rank, SubjectRank _line)
    {
        Component subject = _line.subject() == null
                ? m_messages.text(_sender, AnalyticsMessage.TOP_NO_SUBJECT)
                : Component.text(_line.subject());
        TagResolver common = TagResolver.resolver(number("rank", _rank), Placeholder.component("subject", subject),
                number(COUNT, _line.count()), number("players", _line.players()));
        if (_line.total() == null || _line.average() == null)
        {
            return m_messages.text(_sender, AnalyticsMessage.TOP_LINE, common);
        }
        return m_messages.text(_sender, AnalyticsMessage.TOP_LINE_AMOUNT, common,
                Placeholder.unparsed("total", _line.total().toPlainString()),
                Placeholder.unparsed("average", _line.average().toPlainString()));
    }

    private int flush(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        int pending = m_recorder.pending();
        m_support.runInBackground(sender, m_recorder::flush, written ->
        {
            if (written)
            {
                m_messages.success(sender, AnalyticsMessage.FLUSH_DONE, number(COUNT, pending));
            }
            else
            {
                m_messages.error(sender, AnalyticsMessage.FAILED);
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private TagResolver period(CommandSender _sender, int _days)
    {
        Component period = _days == CommandSupport.ALWAYS
                ? m_messages.text(_sender, AnalyticsMessage.PERIOD_ALWAYS)
                : m_messages.text(_sender, AnalyticsMessage.PERIOD_DAYS, number(DAYS, _days));
        return Placeholder.component("period", period);
    }

    private static TagResolver number(String _name, long _value)
    {
        return Placeholder.unparsed(_name, Long.toString(_value));
    }
}
