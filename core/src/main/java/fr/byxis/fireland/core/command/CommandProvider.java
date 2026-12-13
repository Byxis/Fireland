package fr.byxis.fireland.core.command;

import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import java.util.List;

/**
 * A command: its arguments, permissions and completion in one place.
 */
public interface CommandProvider
{
    /**
     * Build the command and its subcommands.
     *
     * @return the root of the command
     */
    LiteralCommandNode<CommandSourceStack> build();

    /**
     * Say what the command does, for the help of the server.
     *
     * @return one short sentence
     */
    String description();

    /**
     * Get the other names of the command.
     *
     * @return the aliases, without slash
     */
    default List<String> aliases()
    {
        return List.of();
    }
}
