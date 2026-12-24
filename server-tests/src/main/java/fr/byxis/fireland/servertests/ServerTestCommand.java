package fr.byxis.fireland.servertests;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.core.command.CommandProvider;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;

/**
 * The /servertest command: what a test needs and that no command of the game does.
 */
public class ServerTestCommand implements CommandProvider
{
    /** The permission of the command, declared in plugin.yml. */
    static final String PERMISSION = "fireland.servertests.use";

    private final CrashSwitch m_crashSwitch;

    /**
     * Create the command.
     *
     * @param _crashSwitch stops the server
     */
    public ServerTestCommand(CrashSwitch _crashSwitch)
    {
        this.m_crashSwitch = _crashSwitch;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("servertest")
                .requires(source -> source.getSender().hasPermission(PERMISSION))
                .then(Commands.literal("crash")
                        .executes(context ->
                        {
                            m_crashSwitch.crash();
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.literal("after-payment").executes(context ->
                        {
                            m_crashSwitch.crashAfterPayment();
                            context.getSource().getSender().sendMessage(
                                    Component.text("The server will crash after the next payment in tokens."));
                            return Command.SINGLE_SUCCESS;
                        })))
                .build();
    }

    @Override
    public String description()
    {
        return "Crash the test server on purpose";
    }
}
