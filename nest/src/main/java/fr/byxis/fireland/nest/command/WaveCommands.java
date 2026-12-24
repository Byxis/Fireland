package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.definition.Wave;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.expedition.NestWorld;
import fr.byxis.fireland.nest.file.NestEditor;
import fr.byxis.fireland.nest.file.NestEditor.NewWave;
import fr.byxis.fireland.nest.wave.WaveId;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.TreeMap;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;

/**
 * The waves. The map starts them, and the staff creates and removes them.
 */
class WaveCommands
{
    private static final String WAVE = "wave";
    private static final String MONSTER = "monster";
    private static final String AMOUNT = "amount";
    private static final String FIRST_DELAY = "first-delay";
    private static final String DELAY = "delay";
    private static final String FOLLOWS_GROUP_SIZE = "follows-group-size";
    private static final String ACTION = "action";

    private final NestCommandSupport m_support;
    private final ExpeditionService m_expeditions;
    private final WaveSpawner m_waves;
    private final NestEditor m_editor;
    private final NestWorld m_world;

    WaveCommands(NestCommandSupport _support, ExpeditionService _expeditions, WaveSpawner _waves, NestEditor _editor,
            NestWorld _world)
    {
        this.m_support = _support;
        this.m_expeditions = _expeditions;
        this.m_waves = _waves;
        this.m_editor = _editor;
        this.m_world = _world;
    }

    LiteralArgumentBuilder<CommandSourceStack> build()
    {
        return Commands.literal("spawner")
                .then(Commands.literal("activate")
                        .then(m_support.nestArgument().then(waveArgument().executes(this::start))))
                .then(Commands.literal("stop")
                        .then(m_support.nestArgument().then(waveArgument().executes(this::stop))))
                .then(Commands.literal("list").then(m_support.nestArgument().executes(this::list)))
                .then(Commands.literal("remove")
                        .then(m_support.nestArgument().then(waveArgument().executes(this::remove))))
                .then(Commands.literal("create").then(m_support.nestArgument().then(waveArgument().then(buildValues()))));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> buildValues()
    {
        return Commands.argument(MONSTER, StringArgumentType.word())
                .then(Commands.argument(AMOUNT, IntegerArgumentType.integer(1))
                        .then(Commands.argument(FIRST_DELAY, DoubleArgumentType.doubleArg(0))
                                .then(Commands.argument(DELAY, DoubleArgumentType.doubleArg(0))
                                        .then(Commands.argument(FOLLOWS_GROUP_SIZE, BoolArgumentType.bool())
                                                .executes(context -> create(context, null))
                                                .then(Commands.argument(ACTION, StringArgumentType.greedyString())
                                                        .executes(context -> create(context,
                                                                StringArgumentType.getString(context, ACTION))))))));
    }

    private RequiredArgumentBuilder<CommandSourceStack, String> waveArgument()
    {
        return Commands.argument(WAVE, StringArgumentType.word()).suggests((context, builder) ->
        {
            m_support.find(NestCommandSupport.nestOf(context)).ifPresent(nest -> nest.waves().keySet().stream()
                    .filter(name -> name.startsWith(builder.getRemaining())).forEach(builder::suggest));
            return builder.buildFuture();
        });
    }

    private static String waveOf(CommandContext<CommandSourceStack> _context)
    {
        return StringArgumentType.getString(_context, WAVE);
    }

    private int start(CommandContext<CommandSourceStack> _context)
    {
        String name = waveOf(_context);
        return m_support.withNest(_context, (sender, nest) ->
        {
            Wave wave = nest.waves().get(name);
            if (wave == null)
            {
                tellUnknown(sender, nest.id(), name);
                return;
            }
            int players = m_expeditions.in(nest.id()).map(group -> group.members().size()).orElse(0);
            boolean isStarted = m_waves.start(new WaveId(nest.id(), name), wave, players);
            tell(sender, nest.id(), name, isStarted, NestCommandMessage.WAVE_STARTED, NestCommandMessage.WAVE_RUNNING);
        });
    }

    private int stop(CommandContext<CommandSourceStack> _context)
    {
        String name = waveOf(_context);
        return m_support.withNest(_context, (sender, nest) -> tell(sender, nest.id(), name,
                m_waves.stop(new WaveId(nest.id(), name)), NestCommandMessage.WAVE_STOPPED,
                NestCommandMessage.WAVE_NOT_RUNNING));
    }

    private int list(CommandContext<CommandSourceStack> _context)
    {
        return m_support.withNest(_context, (sender, nest) ->
                new TreeMap<>(nest.waves()).forEach((name, wave) -> tellWave(sender, nest, name, wave)));
    }

    private void tellWave(CommandSender _sender, Nest _nest, String _name, Wave _wave)
    {
        ClickEvent click = ClickEvent.callback(reader ->
        {
            if (reader instanceof Player player)
            {
                player.teleport(_wave.at().toLocation(m_world.get()));
            }
        });
        String position = "%.0f %.0f %.0f".formatted(_wave.at().x(), _wave.at().y(), _wave.at().z());
        m_support.info(_sender, NestCommandMessage.WAVE_LINE, _nest.id(), Placeholder.styling("go", click),
                Placeholder.unparsed(WAVE, _name), Placeholder.unparsed(MONSTER, _wave.monster()),
                Placeholders.number(AMOUNT, _wave.amount()), Placeholder.unparsed("position", position));
    }

    private int create(CommandContext<CommandSourceStack> _context, @Nullable String _action)
    {
        String name = waveOf(_context);
        if (!NestEditor.isValidName(name))
        {
            m_support.error(_context.getSource().getSender(), NestCommandMessage.INVALID_NAME, name);
            return 0;
        }
        m_support.common().runForPlayer(_context, player -> m_support.withFile(_context, (sender, nest) ->
        {
            m_editor.putWave(nest, name, new NewWave(StringArgumentType.getString(_context, MONSTER),
                    IntegerArgumentType.getInteger(_context, AMOUNT), DoubleArgumentType.getDouble(_context, FIRST_DELAY),
                    DoubleArgumentType.getDouble(_context, DELAY),
                    BoolArgumentType.getBool(_context, FOLLOWS_GROUP_SIZE), player.getLocation(), _action));
            m_support.success(sender, NestCommandMessage.SAVED, nest);
            m_support.tellMistakes(sender, nest);
        }));
        return Command.SINGLE_SUCCESS;
    }

    private int remove(CommandContext<CommandSourceStack> _context)
    {
        String name = waveOf(_context);
        return m_support.withFile(_context, (sender, nest) ->
        {
            if (m_editor.removeWave(nest, name))
            {
                m_waves.stop(new WaveId(nest, name));
                m_support.success(sender, NestCommandMessage.SAVED, nest);
                m_support.tellMistakes(sender, nest);
            }
            else
            {
                tellUnknown(sender, nest, name);
            }
        });
    }

    private void tellUnknown(CommandSender _sender, String _nest, String _wave)
    {
        m_support.error(_sender, NestCommandMessage.WAVE_UNKNOWN, _nest, Placeholder.unparsed(WAVE, _wave));
    }

    private void tell(CommandSender _sender, String _nest, String _wave, boolean _isDone, NestCommandMessage _done,
            NestCommandMessage _nothing)
    {
        if (_isDone)
        {
            m_support.success(_sender, _done, _nest, Placeholder.unparsed(WAVE, _wave));
        }
        else
        {
            m_support.error(_sender, _nothing, _nest, Placeholder.unparsed(WAVE, _wave));
        }
    }
}
