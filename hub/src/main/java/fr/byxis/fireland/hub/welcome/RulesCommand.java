package fr.byxis.fireland.hub.welcome;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * The /rules command: a player reads the rules again.
 */
public class RulesCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final WelcomeDialogs m_dialogs;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _dialogs the window of the rules
     */
    public RulesCommand(CommandSupport _support, WelcomeDialogs _dialogs)
    {
        this.m_support = _support;
        this.m_dialogs = _dialogs;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("rules")
                .requires(CommandSupport.requires(HubPermission.RULES_READ))
                .executes(context ->
                {
                    m_support.runForPlayer(context, player ->
                            player.showDialog(m_dialogs.createRules(m_support.messages().languageOf(player))));
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Read the rules of the server";
    }
}
