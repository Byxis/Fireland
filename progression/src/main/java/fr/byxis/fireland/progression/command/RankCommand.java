package fr.byxis.fireland.progression.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.grade.GradeMessages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;

/**
 * The /rank command, with which the staff changes the messages of the paid ranks.
 */
public class RankCommand implements CommandProvider
{
    private static final String GRADE = "rank";
    private static final String MESSAGE = "message";
    private static final String TEXT = "text";

    private final CommandSupport m_support;
    private final GradeMessages m_grades;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _grades  the messages of the paid ranks
     */
    public RankCommand(CommandSupport _support, GradeMessages _grades)
    {
        this.m_support = _support;
        this.m_grades = _grades;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("rank")
                .requires(CommandSupport.requires(ProgressionPermission.RANK_MANAGE))
                .then(Commands.argument(GRADE, StringArgumentType.word()).suggests(suggest(m_grades::grades))
                        .then(Commands.argument(MESSAGE, StringArgumentType.word())
                                .suggests(suggest(m_grades::messages))
                                .then(Commands.argument(TEXT, StringArgumentType.greedyString())
                                        .executes(this::change))))
                .build();
    }

    @Override
    public String description()
    {
        return "Change a message of a paid rank";
    }

    private int change(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        String grade = StringArgumentType.getString(_context, GRADE);
        String message = StringArgumentType.getString(_context, MESSAGE);
        String text = StringArgumentType.getString(_context, TEXT);
        if (m_grades.change(grade, message, text))
        {
            m_support.messages().success(sender, ProgressionMessage.GRADE_CHANGED,
                    Placeholder.unparsed("grade", grade), Placeholder.unparsed("message", message),
                    Placeholder.unparsed("text", text));
        }
        else
        {
            m_support.messages().error(sender, ProgressionMessage.GRADE_UNKNOWN);
        }
        return Command.SINGLE_SUCCESS;
    }

    private static SuggestionProvider<CommandSourceStack> suggest(Supplier<List<String>> _names)
    {
        return (context, builder) ->
        {
            _names.get().stream()
                    .filter(name -> name.startsWith(builder.getRemaining().toLowerCase(Locale.ROOT)))
                    .forEach(builder::suggest);
            return builder.buildFuture();
        };
    }
}
