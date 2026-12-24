package fr.byxis.fireland.trade.skin;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.trade.TradePermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

/**
 * The /skins command, which opens the menu of the staff.
 */
public class SkinCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final SkinMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _menu    the menu
     */
    public SkinCommand(CommandSupport _support, SkinMenu _menu)
    {
        this.m_support = _support;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("skins")
                .requires(CommandSupport.requires(TradePermission.SKINS_MANAGE))
                .executes(context ->
                {
                    m_support.runForPlayer(context, m_menu::open);
                    return Command.SINGLE_SUCCESS;
                })
                .build();
    }

    @Override
    public String description()
    {
        return "Choose the skins on sale";
    }
}
