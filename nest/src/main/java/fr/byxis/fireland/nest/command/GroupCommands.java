package fr.byxis.fireland.nest.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.nest.NestTexts;
import fr.byxis.fireland.nest.definition.Difficulty;
import fr.byxis.fireland.nest.definition.Nest;
import fr.byxis.fireland.nest.entry.Doorway;
import fr.byxis.fireland.nest.entry.EntryMessages;
import fr.byxis.fireland.nest.entry.Refusal;
import fr.byxis.fireland.nest.expedition.Expedition;
import fr.byxis.fireland.nest.expedition.ExpeditionService;
import fr.byxis.fireland.nest.wave.WaveSpawner;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * What the staff does with the groups: look at them, add a player and bring a player back.
 */
class GroupCommands
{
    private static final String SEPARATOR = ", ";

    private final NestCommandSupport m_support;
    private final ExpeditionService m_expeditions;
    private final WaveSpawner m_waves;
    private final Doorway m_doorway;
    private final EntryMessages m_refusals;
    private final NestTexts m_texts;

    GroupCommands(NestCommandSupport _support, ExpeditionService _expeditions, WaveSpawner _waves, Doorway _doorway,
            EntryMessages _refusals)
    {
        this.m_support = _support;
        this.m_expeditions = _expeditions;
        this.m_waves = _waves;
        this.m_doorway = _doorway;
        this.m_refusals = _refusals;
        this.m_texts = new NestTexts(_support.common().messages());
    }

    List<LiteralArgumentBuilder<CommandSourceStack>> build()
    {
        return List.of(
                Commands.literal("info").then(m_support.nestArgument()
                        .executes(context -> m_support.withFile(context, this::tellAll))),
                Commands.literal("forcejoin").then(m_support.nestArgument()
                        .then(CommandSupport.playerArgument().executes(this::join))),
                Commands.literal("forcekick").then(CommandSupport.playerArgument().executes(this::kick)));
    }

    private void tellAll(CommandSender _sender, String _nest)
    {
        m_expeditions.in(_nest).ifPresentOrElse(group -> tellGroup(_sender, _nest, group),
                () -> m_support.info(_sender, NestCommandMessage.INFO_FREE, _nest));
        List<String> waves = m_waves.running(_nest);
        if (!waves.isEmpty())
        {
            m_support.info(_sender, NestCommandMessage.INFO_WAVES, _nest,
                    Placeholder.unparsed("waves", String.join(SEPARATOR, waves)));
        }
        m_support.tellMistakes(_sender, _nest);
        m_support.tellWarnings(_sender, _nest);
    }

    private void tellGroup(CommandSender _sender, String _nest, Expedition _group)
    {
        String members = _group.members().stream().map(GroupCommands::nameOf).collect(Collectors.joining(SEPARATOR));
        m_support.info(_sender, NestCommandMessage.INFO_GROUP, _nest,
                Placeholder.component("state", m_texts.of(_sender, _group.state())),
                Placeholder.unparsed("leader", _group.leader().map(GroupCommands::nameOf).orElse("")),
                Placeholder.unparsed("members", members));
        Optional<Difficulty> difficulty = _group.difficulty();
        difficulty.ifPresent(chosen -> m_support.info(_sender, NestCommandMessage.INFO_DIFFICULTY, _nest,
                Placeholder.component("difficulty", m_texts.of(_sender, chosen))));
    }

    private static String nameOf(UUID _player)
    {
        Player player = Bukkit.getPlayer(_player);
        return player == null ? _player.toString() : player.getName();
    }

    private int join(CommandContext<CommandSourceStack> _context)
    {
        return m_support.withNest(_context, (sender, nest) ->
                m_support.common().findConnected(_context).ifPresent(player -> join(sender, player, nest)));
    }

    private void join(CommandSender _sender, Player _player, Nest _nest)
    {
        Optional<Refusal> refusal = m_doorway.force(_player, _nest);
        if (refusal.isPresent())
        {
            m_refusals.refuse(_sender, refusal.get());
        }
        else
        {
            m_support.success(_sender, NestCommandMessage.JOINED, _nest.id(), name(_player));
        }
    }

    private int kick(CommandContext<CommandSourceStack> _context)
    {
        CommandSender sender = _context.getSource().getSender();
        m_support.common().findConnected(_context).ifPresent(player ->
        {
            if (m_expeditions.bringBack(player))
            {
                m_support.common().messages().success(sender, NestCommandMessage.KICKED, name(player));
            }
            else
            {
                m_support.common().messages().error(sender, NestCommandMessage.NOT_INSIDE, name(player));
            }
        });
        return Command.SINGLE_SUCCESS;
    }

    private static TagResolver name(Player _player)
    {
        return Placeholder.unparsed("player", _player.getName());
    }
}
