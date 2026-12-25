package fr.byxis.fireland.world.stash;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import java.util.function.Consumer;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;

/**
 * The /stash command: the staff adds a stash, or finds the nearest one.
 */
public class StashCommand implements CommandProvider
{
    private static final int REACH = 10;

    private final CommandSupport m_support;
    private final Stashes m_stashes;
    private final Marks m_marks;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _stashes the stashes
     * @param _marks  what shows them
     */
    public StashCommand(CommandSupport _support, Stashes _stashes, Marks _marks)
    {
        this.m_support = _support;
        this.m_stashes = _stashes;
        this.m_marks = _marks;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("stash")
                .requires(CommandSupport.requires(WorldPermission.STASH_MANAGE))
                .then(Commands.literal("create").executes(context -> run(context, this::create)))
                .then(Commands.literal("near").executes(context -> run(context, this::showNearest)))
                .build();
    }

    @Override
    public String description()
    {
        return "Add a stash, or find the nearest one";
    }

    private int run(CommandContext<CommandSourceStack> _context, Consumer<Player> _action)
    {
        m_support.runForPlayer(_context, _action);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * Put a stash on the block that a player looks at.
     *
     * @param _player the player
     */
    void create(Player _player)
    {
        Optional<Block> block = Optional.ofNullable(_player.getTargetBlockExact(REACH));
        block.map(StashPlace::of).ifPresentOrElse(place ->
        {
            m_stashes.add(place);
            m_marks.refresh();
            m_support.messages().success(_player, WorldMessage.STASH_CREATED);
        }, () -> m_support.messages().error(_player, WorldMessage.STASH_NO_BLOCK));
    }

    /**
     * Tell a player where the nearest stash is.
     *
     * @param _player the player
     */
    void showNearest(Player _player)
    {
        m_stashes.nearestTo(_player.getLocation()).ifPresentOrElse(
                place -> m_support.messages().info(_player, WorldMessage.STASH_NEAREST,
                        Placeholders.number("x", place.x()), Placeholders.number("y", place.y()),
                        Placeholders.number("z", place.z()),
                        Placeholders.number("count", m_stashes.countIn(place.world()))),
                () -> m_support.messages().error(_player, WorldMessage.STASH_NONE));
    }
}
