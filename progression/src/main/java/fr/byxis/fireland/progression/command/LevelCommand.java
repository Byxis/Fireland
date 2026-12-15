package fr.byxis.fireland.progression.command;

import static fr.byxis.fireland.common.message.Placeholders.number;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.progression.ProgressionMessage;
import fr.byxis.fireland.progression.ProgressionPermission;
import fr.byxis.fireland.progression.level.LevelProgress;
import fr.byxis.fireland.progression.level.Levels;
import fr.byxis.fireland.progression.menu.LevelMenu;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.function.ObjIntConsumer;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.entity.Player;

/**
 * The /level command. The staff changes only the connected players.
 */
public class LevelCommand implements CommandProvider
{
    private static final String AMOUNT = "amount";

    private final CommandSupport m_support;
    private final Levels m_levels;
    private final LevelMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _levels  the levels
     * @param _menu    the menu of the levels
     */
    public LevelCommand(CommandSupport _support, Levels _levels, LevelMenu _menu)
    {
        this.m_support = _support;
        this.m_levels = _levels;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("level")
                .executes(context ->
                {
                    m_support.runForPlayer(context, player -> m_menu.open(player, null));
                    return Command.SINGLE_SUCCESS;
                })
                .then(change("set", IntegerArgumentType.integer(0, m_levels.curve().maximum()), m_levels::set))
                .then(change("add", IntegerArgumentType.integer(1), m_levels::grant))
                .build();
    }

    @Override
    public String description()
    {
        return "Show your level and take its rewards, or change the level of a player";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("lvl");
    }

    private LiteralArgumentBuilder<CommandSourceStack> change(String _name, IntegerArgumentType _amount,
            ObjIntConsumer<Player> _change)
    {
        return Commands.literal(_name)
                .requires(CommandSupport.requires(ProgressionPermission.LEVEL_MANAGE))
                .then(CommandSupport.playerArgument()
                        .then(Commands.argument(AMOUNT, _amount).executes(context -> run(context, _change))));
    }

    private int run(CommandContext<CommandSourceStack> _context, ObjIntConsumer<Player> _change)
    {
        m_support.findConnected(_context).ifPresent(player ->
        {
            _change.accept(player, IntegerArgumentType.getInteger(_context, AMOUNT));
            LevelProgress progress = m_levels.progressOf(player);
            m_support.messages().success(_context.getSource().getSender(), ProgressionMessage.LEVEL_CHANGED,
                    Placeholder.unparsed("player", player.getName()), number("level", progress.level()),
                    number("experience", progress.experience()));
        });
        return Command.SINGLE_SUCCESS;
    }
}
