package fr.byxis.fireland.analytics.command;

import com.mojang.brigadier.suggestion.SuggestionProvider;
import fr.byxis.fireland.analytics.AnalyticsMessage;
import fr.byxis.fireland.core.message.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * What every subcommand needs: the texts, the slow work off the main thread, and the shared arguments.
 */
public class CommandSupport
{
    /** The number of days that means no limit. */
    static final int ALWAYS = 0;

    private final Messages m_messages;
    private final Executor m_background;
    private final Executor m_mainThread;
    private final Logger m_logger;
    private final List<String> m_types;

    /**
     * Create the support.
     *
     * @param _messages   the texts
     * @param _background runs the slow work
     * @param _mainThread runs what touches the game
     * @param _logger     the logger that reports the errors
     * @param _types      the names of the types of facts
     */
    public CommandSupport(Messages _messages, Executor _background, Executor _mainThread, Logger _logger,
            List<String> _types)
    {
        this.m_messages = _messages;
        this.m_background = _background;
        this.m_mainThread = _mainThread;
        this.m_logger = _logger;
        this.m_types = List.copyOf(_types);
    }

    Messages messages()
    {
        return m_messages;
    }

    /**
     * Do a slow work in the background, then use its result on the main thread.
     * If the work fails, the error is logged and the sender is told.
     *
     * @param _sender who typed the command
     * @param _work   the slow work, which must not touch the game
     * @param _then   uses the result
     * @param <T>     the type of the result
     */
    <T> void runInBackground(CommandSender _sender, Callable<T> _work, Consumer<T> _then)
    {
        m_background.execute(() ->
        {
            try
            {
                T result = _work.call();
                m_mainThread.execute(() -> _then.accept(result));
            }
            catch (Exception e)
            {
                m_logger.log(Level.SEVERE, "A /stats command failed", e);
                m_mainThread.execute(() -> m_messages.error(_sender, AnalyticsMessage.FAILED));
            }
        });
    }

    /**
     * Find a type of fact by its name, in any case, and tell the sender if there is none.
     *
     * @param _sender who typed the command
     * @param _name   the typed name
     * @return the name as it is stored, or empty
     */
    Optional<String> findType(CommandSender _sender, String _name)
    {
        Optional<String> type = m_types.stream().filter(_name::equalsIgnoreCase).findFirst();
        if (type.isEmpty())
        {
            m_messages.error(_sender, AnalyticsMessage.UNKNOWN_TYPE, Placeholder.unparsed("type", _name));
        }
        return type;
    }

    List<String> types()
    {
        return m_types;
    }

    static Optional<Instant> since(Clock _clock, int _days)
    {
        return _days == ALWAYS ? Optional.empty() : Optional.of(_clock.instant().minus(Duration.ofDays(_days)));
    }

    static SuggestionProvider<CommandSourceStack> suggest(List<String> _options)
    {
        return suggest(() -> _options);
    }

    static SuggestionProvider<CommandSourceStack> suggest(Supplier<Collection<String>> _options)
    {
        return (context, builder) ->
        {
            _options.get().stream()
                    .filter(option -> option.toLowerCase(Locale.ROOT).startsWith(builder.getRemainingLowerCase()))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }
}
