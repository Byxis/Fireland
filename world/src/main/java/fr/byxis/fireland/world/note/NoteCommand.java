package fr.byxis.fireland.world.note;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.Optional;
import java.util.function.BiConsumer;
import org.bukkit.entity.Player;

/**
 * The /fnote command: the staff writes the note they look at.
 */
public class NoteCommand implements CommandProvider
{
    private static final int REACH = 10;

    private final CommandSupport m_support;
    private final BiConsumer<Player, NotePlace> m_editor;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _editor  opens the window where a note is written
     */
    public NoteCommand(CommandSupport _support, BiConsumer<Player, NotePlace> _editor)
    {
        this.m_support = _support;
        this.m_editor = _editor;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        return Commands.literal("fnote")
                .requires(CommandSupport.requires(WorldPermission.NOTE_EDIT))
                .executes(this::run)
                .build();
    }

    @Override
    public String description()
    {
        return "Write the note in front of you";
    }

    private int run(CommandContext<CommandSourceStack> _context)
    {
        m_support.runForPlayer(_context, player -> Optional.ofNullable(player.getTargetBlockExact(REACH))
                .flatMap(NotePlace::of)
                .ifPresentOrElse(place -> m_editor.accept(player, place),
                        () -> m_support.messages().error(player, WorldMessage.NOTE_NOT_FOUND)));
        return Command.SINGLE_SUCCESS;
    }
}
