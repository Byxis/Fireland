package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.nest.NestPermission;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.NestFrames;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.file.NestEditor;
import fr.byxis.fireland.nest.file.Nests;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.logging.Logger;

/**
 * The /essaim command, for the command blocks of the map and for the staff. It keeps its French name, because the map uses it.
 */
public class NestCommand implements CommandProvider
{
    private final MapCommands m_map;
    private final GroupCommands m_groups;
    private final FileCommands m_files;
    private final WaveCommands m_waves;

    /**
     * Create the command.
     *
     * @param _support     what the commands share
     * @param _nests       the nests
     * @param _editor      changes their files
     * @param _expeditions the groups
     * @param _waves       the monsters
     * @param _world       the world of the nests
     * @param _doorway     the way in
     * @param _refusals    explains the refusals
     * @param _frames      the frames that open the nests
     * @param _logger      reports a file that cannot be changed
     */
    public NestCommand(CommandSupport _support, Nests _nests, NestEditor _editor, ExpeditionService _expeditions,
            WaveSpawner _waves, NestWorld _world, Doorway _doorway, EntryMessages _refusals, NestFrames _frames,
            Logger _logger)
    {
        NestCommandSupport support = new NestCommandSupport(_support, _nests, _expeditions, _logger);
        this.m_map = new MapCommands(support, _expeditions, _world);
        this.m_groups = new GroupCommands(support, _expeditions, _waves, _doorway, _refusals);
        this.m_files = new FileCommands(support, _nests, _editor, _expeditions, _frames);
        this.m_waves = new WaveCommands(support, _expeditions, _waves, _editor, _world);
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("essaim")
                .requires(CommandSupport.requires(NestPermission.MANAGE))
                .then(m_waves.build());
        m_map.build().forEach(root::then);
        m_groups.build().forEach(root::then);
        m_files.build().forEach(root::then);
        return root.build();
    }

    @Override
    public String description()
    {
        return "Manage the nests";
    }

    @Override
    public List<String> aliases()
    {
        return List.of("nest");
    }
}
