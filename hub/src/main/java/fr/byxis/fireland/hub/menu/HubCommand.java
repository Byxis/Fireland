package fr.byxis.fireland.hub.menu;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.hub.HubPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.function.BiPredicate;
import org.bukkit.entity.Player;

/**
 * The /hub command. The staff opens the main menu, and the console opens it for a player who clicked on the steward.
 */
public class HubCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final MainMenu m_menu;
    private final BiPredicate<Player, Runnable> m_nationChoice;

    /**
     * Create the command.
     *
     * @param _support      what the commands share
     * @param _menu         the main menu
     * @param _nationChoice asks a player to choose their nation, with what to do if they answer later. False if they have
     *                      nothing to choose
     */
    public HubCommand(CommandSupport _support, MainMenu _menu, BiPredicate<Player, Runnable> _nationChoice)
    {
        this.m_support = _support;
        this.m_menu = _menu;
        this.m_nationChoice = _nationChoice;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("hub")
                .requires(CommandSupport.requires(HubPermission.HUB_OPEN))
                .executes(context ->
                {
                    m_support.runForPlayer(context, m_menu::open);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("open").then(CommandSupport.playerArgument().executes(context ->
                {
                    m_support.findConnected(context).ifPresent(this::visit);
                    return Command.SINGLE_SUCCESS;
                })))
                .build();
    }

    @Override
    public List<String> aliases()
    {
        return List.of("intendant");
    }

    @Override
    public String description()
    {
        return "Open the main menu";
    }

    private void visit(Player _player)
    {
        if (!m_nationChoice.test(_player, () -> m_menu.open(_player)))
        {
            m_menu.open(_player);
        }
    }
}
