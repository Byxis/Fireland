package fr.byxis.fireland.progression.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.menu.QuestMenu;
import fr.byxis.fireland.progression.quest.Quests;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * The /quests command.
 */
public class QuestsCommand implements CommandProvider
{
    private final CommandSupport m_support;
    private final Quests m_quests;
    private final QuestMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _quests  the quests
     * @param _menu    the menu of the quests
     */
    public QuestsCommand(CommandSupport _support, Quests _quests, QuestMenu _menu)
    {
        this.m_support = _support;
        this.m_quests = _quests;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("quests")
                .executes(context ->
                {
                    m_support.runForPlayer(context, player -> m_menu.open(player, null));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("reset")
                        .requires(CommandSupport.requires(ProgressionPermission.QUESTS_MANAGE))
                        .then(CommandSupport.playerArgument().executes(this::reset)))
                .build();
    }

    @Override
    public String description()
    {
        return "Show your quests of the day";
    }

    private int reset(CommandContext<CommandSourceStack> _context)
    {
        m_support.findConnected(_context).ifPresent(player ->
        {
            m_quests.reset(player);
            m_support.messages().success(_context.getSource().getSender(), ProgressionMessage.QUEST_RESET,
                    Placeholder.unparsed("player", player.getName()));
        });
        return Command.SINGLE_SUCCESS;
    }
}
