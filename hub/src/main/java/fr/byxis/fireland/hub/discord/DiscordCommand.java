package fr.byxis.fireland.hub.discord;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.message.Messages;
import fr.byxis.fireland.hub.HubMessage;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * The /discord command, which shows the link of the Discord server.
 */
public class DiscordCommand implements CommandProvider
{
    private final Messages m_messages;

    /**
     * Create the command.
     *
     * @param _messages the texts shown to players
     */
    public DiscordCommand(Messages _messages)
    {
        this.m_messages = _messages;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("discord")
                .executes(context ->
                {
                    m_messages.success(context.getSource().getSender(), HubMessage.DISCORD_INVITATION);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Show the link of the Discord server";
    }
}
