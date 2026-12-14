package fr.byxis.fireland.economy.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.economy.EconomyMessage;
import fr.byxis.fireland.economy.EconomyPermission;
import fr.byxis.fireland.economy.booster.BoosterLevel;
import fr.byxis.fireland.economy.booster.BoosterMenu;
import fr.byxis.fireland.economy.booster.Boosters;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import org.bukkit.command.CommandSender;

/**
 * The /booster command. The players only see the line: they buy a booster from the intendant.
 */
public class BoosterCommand implements CommandProvider
{
    private static final String LEVEL = "level";
    private static final String HOURS = "hours";
    private static final int MAXIMUM_HOURS = 168;

    private final CommandSupport m_support;
    private final Boosters m_boosters;
    private final BoosterMenu m_menu;

    /**
     * Create the command.
     *
     * @param _support  what the commands share
     * @param _boosters the boosters
     * @param _menu     the menu of the line
     */
    public BoosterCommand(CommandSupport _support, Boosters _boosters, BoosterMenu _menu)
    {
        this.m_support = _support;
        this.m_boosters = _boosters;
        this.m_menu = _menu;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("booster")
                .requires(CommandSupport.requires(EconomyPermission.BOOSTER_VIEW, EconomyPermission.BOOSTER_MANAGE))
                .executes(this::open)
                .then(Commands.literal("create")
                        .requires(CommandSupport.requires(EconomyPermission.BOOSTER_MANAGE))
                        .then(Commands.argument(LEVEL, IntegerArgumentType.integer(1, BoosterLevel.MAXIMUM))
                                .then(Commands.argument(HOURS, IntegerArgumentType.integer(1, MAXIMUM_HOURS))
                                        .executes(this::create))))
                .then(Commands.literal("stop")
                        .requires(CommandSupport.requires(EconomyPermission.BOOSTER_MANAGE))
                        .executes(this::stop))
                .build();
    }

    @Override
    public String description()
    {
        return "Show the active booster and the line";
    }

    private int open(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, m_menu::open);
        return Command.SINGLE_SUCCESS;
    }

    private int create(CommandContext<CommandSourceStack> _context)
    {
        BoosterLevel level = new BoosterLevel(IntegerArgumentType.getInteger(_context, LEVEL));
        int hours = IntegerArgumentType.getInteger(_context, HOURS);
        m_support.runForPlayer(_context, player -> m_boosters.add(player.getUniqueId(), level, hours, null,
                booster -> m_support.messages().success(player, EconomyMessage.BOOSTER_CREATED),
                () -> m_support.messages().error(player, EconomyMessage.UNAVAILABLE)));
        return Command.SINGLE_SUCCESS;
    }

    private int stop(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        if (m_boosters.stop())
        {
            m_support.messages().success(sender, EconomyMessage.BOOSTER_STOPPED);
        }
        else
        {
            m_support.messages().error(sender, EconomyMessage.BOOSTER_NONE);
        }
        return Command.SINGLE_SUCCESS;
    }
}
