package fr.byxis.fireland.world.envoy;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import fr.byxis.fireland.common.command.CommandSupport;
import fr.byxis.fireland.common.message.Placeholders;
import fr.byxis.fireland.common.place.BlockPlace;
import fr.byxis.fireland.core.command.CommandProvider;
import fr.byxis.fireland.world.WorldMessage;
import fr.byxis.fireland.world.WorldPermission;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import java.util.List;
import java.util.Locale;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/**
 * The /envoy command: the staff manages the places of the drop and makes one appear.
 */
public class EnvoyCommand implements CommandProvider
{
    private static final int REACH = 10;

    private final CommandSupport m_support;
    private final EnvoyPlaces m_places;
    private final Envoys m_envoys;

    /**
     * Create the command.
     *
     * @param _support what the commands share
     * @param _places  where a drop can appear
     * @param _envoys  the drop
     */
    public EnvoyCommand(CommandSupport _support, EnvoyPlaces _places, Envoys _envoys)
    {
        this.m_support = _support;
        this.m_places = _places;
        this.m_envoys = _envoys;
    }

    @Override
    public LiteralCommandNode<CommandSourceStack> build()
    {
        LiteralArgumentBuilder<CommandSourceStack> start = Commands.literal("start")
                .executes(context -> report(context.getSource().getSender(), m_envoys.startWeekDay()));
        for (EnvoyKind kind : EnvoyKind.values())
        {
            start.then(Commands.literal(kind.name().toLowerCase(Locale.ROOT))
                    .executes(context -> report(context.getSource().getSender(), m_envoys.start(kind))));
        }
        return Commands.literal("envoy")
                .requires(CommandSupport.requires(WorldPermission.ENVOY_MANAGE))
                .then(Commands.literal("add").executes(context ->
                {
                    m_support.runForPlayer(context, this::add);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("remove").executes(context ->
                {
                    m_support.runForPlayer(context, this::remove);
                    return Command.SINGLE_SUCCESS;
                }))
                .then(Commands.literal("list").executes(context -> list(context.getSource().getSender())))
                .then(start)
                .build();
    }

    @Override
    public String description()
    {
        return "Manage the places of the supply drop, or make one appear";
    }

    void add(Player _player)
    {
        Block target = _player.getTargetBlockExact(REACH);
        if (target == null)
        {
            m_support.messages().error(_player, WorldMessage.ENVOY_NO_BLOCK);
            return;
        }
        BlockPlace place = BlockPlace.of(target.getLocation().add(0, 1, 0));
        if (m_places.add(place))
        {
            tell(_player, WorldMessage.ENVOY_PLACE_ADDED, place);
        }
        else
        {
            m_support.messages().error(_player, WorldMessage.ENVOY_PLACE_KNOWN);
        }
    }

    void remove(Player _player)
    {
        m_places.removeNearest(BlockPlace.of(_player.getLocation())).ifPresentOrElse(
                place -> tell(_player, WorldMessage.ENVOY_PLACE_REMOVED, place),
                () -> m_support.messages().error(_player, WorldMessage.ENVOY_NO_PLACE));
    }

    private int list(CommandSender _sender)
    {
        List<BlockPlace> places = m_places.all();
        if (places.isEmpty())
        {
            m_support.messages().error(_sender, WorldMessage.ENVOY_NO_PLACE);
        }
        places.forEach(place -> tell(_sender, WorldMessage.ENVOY_PLACE_LISTED, place));
        return Command.SINGLE_SUCCESS;
    }

    private int report(CommandSender _sender, boolean _isStarted)
    {
        if (!_isStarted)
        {
            m_support.messages().error(_sender, WorldMessage.ENVOY_NOT_STARTED);
        }
        return Command.SINGLE_SUCCESS;
    }

    private void tell(CommandSender _sender, WorldMessage _message, BlockPlace _place)
    {
        m_support.messages().info(_sender, _message, Placeholder.unparsed("world", _place.world()),
                Placeholders.number("x", _place.x()), Placeholders.number("y", _place.y()),
                Placeholders.number("z", _place.z()));
    }
}
