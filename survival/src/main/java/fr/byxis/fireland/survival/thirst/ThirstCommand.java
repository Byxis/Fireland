package fr.byxis.fireland.survival.thirst;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.core.session.SessionStore;
import fr.byxis.fireland.survival.SurvivalMessage;
import fr.byxis.fireland.survival.SurvivalPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;

/**
 * The /thirst command: the staff changes the thirst of a connected player.
 */
public class ThirstCommand implements CommandProvider
{
    private static final String AMOUNT = "amount";

    private final CommandSupport m_support;
    private final SessionStore<Thirst> m_store;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _store   the thirst of the connected players
     */
    public ThirstCommand(CommandSupport _support, SessionStore<Thirst> _store)
    {
        this.m_support = _support;
        this.m_store = _store;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("thirst")
                .requires(CommandSupport.requires(SurvivalPermission.THIRST_SET))
                .then(CommandSupport.playerArgument()
                        .then(Commands.argument(AMOUNT, DoubleArgumentType.doubleArg(0, Thirst.MAXIMUM))
                                .executes(this::run)))
                .build();
    }

    @Override
    public String description()
    {
        return "Change the thirst of a player";
    }

    private int run(CommandContext<CommandSourceStack> _context)
    {
        double amount = DoubleArgumentType.getDouble(_context, AMOUNT);
        m_support.findConnected(_context).filter(player -> m_store.find(player.getUniqueId()).isPresent())
                .ifPresent(player ->
                {
                    Thirst thirst = m_store.update(player.getUniqueId(), current -> current.withLevel(amount));
                    player.setExp((float) (thirst.level() / Thirst.MAXIMUM));
                    m_support.messages().success(_context.getSource().getSender(), SurvivalMessage.THIRST_CHANGED,
                            Placeholder.unparsed("player", player.getName()),
                            Placeholder.unparsed(AMOUNT, String.valueOf(thirst.level())));
                });
        return Command.SINGLE_SUCCESS;
    }
}
