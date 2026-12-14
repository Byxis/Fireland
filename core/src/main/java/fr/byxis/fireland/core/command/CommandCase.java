package fr.byxis.fireland.core.command;

import com.mojang.brigadier.tree.ArgumentCommandNode;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Corrects the capital letters of a typed command, because the server only knows the exact names. The values typed by
 * the player, such as a name, do not change.
 */
public class CommandCase
{
    private static final String SEPARATOR = " ";

    private final Map<String, CommandNode<?>> m_commands = new HashMap<>();

    /**
     * Add a command.
     *
     * @param _command the command
     * @param _aliases its other names
     */
    public void add(LiteralCommandNode<?> _command, Iterable<String> _aliases)
    {
        m_commands.put(_command.getLiteral(), _command);
        _aliases.forEach(alias -> m_commands.put(alias, _command));
    }

    /**
     * Write the name of the command and of its subcommands as the server knows them.
     *
     * @param _line the typed command, without slash
     * @return the command to run
     */
    public String correct(String _line)
    {
        String[] words = _line.split(SEPARATOR, -1);
        words[0] = words[0].toLowerCase(Locale.ROOT);
        Optional<? extends CommandNode<?>> node = Optional.ofNullable(m_commands.get(words[0]));
        for (int i = 1; i < words.length && node.isPresent(); i++)
        {
            String word = words[i];
            Optional<? extends LiteralCommandNode<?>> literal = node.get().getChildren().stream()
                    .filter(LiteralCommandNode.class::isInstance)
                    .map(child -> (LiteralCommandNode<?>) child)
                    .filter(child -> child.getLiteral().equalsIgnoreCase(word))
                    .findFirst();
            if (literal.isPresent())
            {
                words[i] = literal.get().getLiteral();
                node = literal;
            }
            else
            {
                node = node.get().getChildren().stream().filter(ArgumentCommandNode.class::isInstance).findFirst();
            }
        }
        return String.join(SEPARATOR, words);
    }
}
